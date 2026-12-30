import { env } from '@/config/env';
import { addDays, todayISO } from '@/lib/date';
import { formatDate } from '@/lib/format';
import { authApi } from './auth.api';
import { ApiError, http } from './http';
import { db, delay, mockNotify, nextId, type MockAsset } from './mock/db';
import type { Asset, AssetAvailability, AssetCategory, AssetConflict, AssetImportRequest, AssetImportResult, AssetImportRow, CreateAssetRequest, Handover, Reservation, ReservationStatus, ReserveRequest, ReturnRequest } from '@/types';

// --- Mock of the backend's lock rules (AssetService / ReservationService) ---

const NOT_PICKED_UP: ReservationStatus[] = ['PENDING', 'CONFIRMED'];
const assetOf = (r: Reservation) => db.assets.find((a) => a.id === r.assetId)!;
const maxDate = (a: string, b: string) => (a > b ? a : b);

/** An item still out counts as coming back today */
const lockedUntil = (r: Reservation): string =>
  r.status === 'PICKED_UP' ? maxDate(r.lockEndDate, addDays(todayISO(), assetOf(r).maintenanceBufferDays)) : r.lockEndDate;

/** Reservations still holding the item on `from` or later, by start date */
const activeOf = (assetId: string, from: string) =>
  db.reservations
    .filter((r) => r.assetId === assetId && r.status !== 'CANCELLED' && (r.lockEndDate >= from || r.status === 'PICKED_UP'))
    .sort((a, b) => a.startDate.localeCompare(b.startDate));

/** The reservation keeping the item busy longest within [start, end + buffer] */
const blocking = (asset: MockAsset, start: string, end: string): Reservation | undefined => {
  const lockEnd = addDays(end, asset.maintenanceBufferDays);
  return activeOf(asset.id, start)
    .filter((r) => r.startDate <= lockEnd && lockedUntil(r) >= start)
    .sort((a, b) => lockedUntil(b).localeCompare(lockedUntil(a)))[0];
};

const toAsset = (a: MockAsset): Asset => {
  const today = todayISO();
  const active = activeOf(a.id, today);
  let status: Asset['status'] = a.outOfService ? 'MAINTENANCE' : 'AVAILABLE';
  for (const r of active) {
    if (today < r.startDate) continue;
    const back = r.status === 'RETURNED' && today >= r.endDate;
    if (!back && (r.status === 'PICKED_UP' || today <= r.endDate)) {
      status = 'IN_USE';
      break;
    }
    if (r.lockEndDate > r.endDate && today <= r.lockEndDate) {
      status = 'MAINTENANCE';
      break;
    }
  }
  return { ...a, status, nextBookingDate: active.map((r) => r.startDate).filter((d) => d >= today)[0] ?? null };
};

/** Also used by the mock dashboard */
export const mockAssets = (): Asset[] => db.assets.map(toAsset);

const summary = (r: Reservation) => `${r.assetCode} (${r.assetName}) cho ${r.clientName ?? '—'}, ${formatDate(r.startDate)} – ${formatDate(r.endDate)}.`;

function mockReservation(id: string): Reservation {
  const r = db.reservations.find((x) => x.id === id);
  if (!r) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy giữ lịch');
  return r;
}

/** A cancelled booking or contract gives back what was held for it and hasn't been picked up */
export function releaseMockReservations(which: (r: Reservation) => boolean) {
  db.reservations.filter((r) => NOT_PICKED_UP.includes(r.status) && which(r)).forEach((r) => (r.status = 'CANCELLED'));
}

const IMPORT_CATEGORIES: Record<string, AssetCategory> = {
  'váy': 'DRESS', dress: 'DRESS', vest: 'SUIT', suit: 'SUIT', 'thiết bị': 'CAMERA_EQUIPMENT', camera_equipment: 'CAMERA_EQUIPMENT',
};

/** Mock of the backend's CSV reading: BOM, ',' or ';' guessed from the header, quoted cells; records after the header, blank ones dropped */
function parseCsv(text: string): Array<{ line: number; cells: string[] }> {
  text = text.replace(/^\uFEFF/, '');
  const header = text.split('\n')[0];
  const delimiter = (header.match(/;/g)?.length ?? 0) > (header.match(/,/g)?.length ?? 0) ? ';' : ',';
  const out: Array<{ line: number; cells: string[] }> = [];
  let cells: string[] = [], cell = '', quoted = false, line = 1, start = 1;
  const end = () => {
    cells.push(cell);
    if (start > 1 && cells.some((c) => c.trim())) out.push({ line: start, cells });
    cells = []; cell = ''; start = ++line;
  };
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (quoted) {
      if (c === '"' && text[i + 1] === '"') { cell += '"'; i++; }
      else if (c === '"') quoted = false;
      else { if (c === '\n') line++; cell += c; }
    } else if (c === '"') quoted = true;
    else if (c === delimiter) { cells.push(cell); cell = ''; }
    else if (c === '\r' && text[i + 1] === '\n') continue;
    else if (c === '\n' || c === '\r') end();
    else cell += c;
  }
  if (cell || cells.length) end();
  return out;
}

const same = (a: string, b: string) => a.toUpperCase() === b.toUpperCase();

export const assetsApi = {
  /** GET /admin/assets?category */
  list(category?: AssetCategory): Promise<Asset[]> {
    if (!env.useMock) return http.get('/admin/assets', { category });
    return delay(mockAssets().filter((a) => !category || a.category === category));
  },

  /** GET /admin/assets/conflicts — reservations of the same item whose lock windows overlap */
  getConflicts(): Promise<AssetConflict[]> {
    if (!env.useMock) return http.get('/admin/assets/conflicts');
    return delay(
      db.assets.flatMap((a) =>
        activeOf(a.id, todayISO()).flatMap((next, i, list) => {
          const prev = list[i - 1];
          return prev && next.startDate <= lockedUntil(prev)
            ? [{ assetCode: a.code, assetName: a.name, date: next.startDate, message: `Sản phẩm "${a.code} (${a.name})" đang được xếp cho 2 lịch thuê chồng lấn: ${formatDate(prev.startDate)} và ${formatDate(next.startDate)} (bảo dưỡng đến ${formatDate(lockedUntil(prev))}). Vui lòng kiểm tra lại lịch.` }]
            : [];
        }),
      ),
    );
  },

  /** POST /admin/assets — any code up to 20 characters, unique whatever the case (CR-36) */
  create(req: CreateAssetRequest): Promise<Asset> {
    if (!env.useMock) return http.post('/admin/assets', req);
    if (db.assets.some((a) => same(a.code, req.code))) throw new ApiError(409, 'ASSET_CODE_EXISTS', `Mã sản phẩm ${req.code} đã tồn tại`);
    const asset: MockAsset = { ...req, id: nextId('as'), outOfService: false };
    db.assets.push(asset);
    return delay(toAsset(asset));
  },

  /** POST /admin/assets/import (FN-ADM-ASSET-05, CR-19) — preview, or import the valid rows */
  importFile(req: AssetImportRequest): Promise<AssetImportResult> {
    if (!env.useMock) return http.post('/admin/assets/import', req);
    // shortcut: the demo reads CSV only; .xlsx needs the backend's Excel reader
    if (!/\.csv$/i.test(req.fileName)) throw new ApiError(400, 'BAD_REQUEST', 'Bản demo chỉ đọc file .csv; bản thật đọc cả .xlsx');
    const lines = parseCsv(new TextDecoder().decode(Uint8Array.from(atob(req.content), (c) => c.charCodeAt(0))));
    const sheets = [{ name: null, matches: true, rows: Math.min(lines.length, 1001), selected: true }];
    if (lines.length > 1000) {
      if (req.apply) throw new ApiError(400, 'BAD_REQUEST', 'Mỗi lần nhập tối đa 1000 dòng');
      return delay({ applied: false, created: 0, updated: 0, skipped: 0, errors: 0, tooManyRows: true, sheets, rows: [] });
    }
    const seen = new Set<string>();
    const rows = lines.map(({ line, cells }): AssetImportRow => {
      const cell = (i: number) => (cells[i] ?? '').trim();
      const code = cell(0);
      const category = IMPORT_CATEGORIES[cell(2).toLowerCase()] ?? null;
      const days = /^\d+$/.test(cell(4)) && Number(cell(4)) <= 30 ? Number(cell(4)) : null;
      const old = db.assets.find((a) => same(a.code, code));
      const error = !code || code.length > 20 ? 'Mã bắt buộc, tối đa 20 ký tự'
        : seen.has(code.toUpperCase()) ? 'Trùng mã trong file'
        : !cell(1) || cell(1).length > 200 ? 'Tên bắt buộc, tối đa 200 ký tự'
        : !category ? 'Loại phải là Váy, Vest hoặc Thiết bị'
        : cell(3).length > 20 ? 'Size tối đa 20 ký tự'
        : days === null ? 'Số ngày giặt hấp phải là số nguyên từ 0 đến 30'
        : old && old.category !== category ? 'Loại khác với món đã có trong kho' : null;
      seen.add(code.toUpperCase());
      const status = error ? 'ERROR' : !old ? 'NEW' : req.updateExisting ? 'UPDATE' : 'SKIP';
      return { sheet: null, row: line, code, name: cell(1), category, size: cell(3) || 'N/A', maintenanceBufferDays: days, status, error };
    });
    if (req.apply) {
      for (const r of rows) {
        const fields = { name: r.name, size: r.size, maintenanceBufferDays: r.maintenanceBufferDays! };
        if (r.status === 'NEW') db.assets.push({ id: nextId('as'), code: r.code, category: r.category!, outOfService: false, ...fields });
        if (r.status === 'UPDATE') Object.assign(db.assets.find((a) => same(a.code, r.code))!, fields);
      }
    }
    const count = (s: AssetImportRow['status']) => rows.filter((r) => r.status === s).length;
    return delay({ applied: req.apply, created: count('NEW'), updated: count('UPDATE'), skipped: count('SKIP'), errors: count('ERROR'), tooManyRows: false, sheets, rows });
  },

  /** PATCH /admin/assets/{id}/status (FN-ADM-ASSET-02) — broken (MAINTENANCE) or repaired (AVAILABLE) */
  setStatus(id: string, status: 'AVAILABLE' | 'MAINTENANCE'): Promise<Asset> {
    if (!env.useMock) return http.patch(`/admin/assets/${id}/status`, { status });
    const asset = db.assets.find((a) => a.id === id);
    if (!asset) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy sản phẩm');
    asset.outOfService = status === 'MAINTENANCE';
    return delay(toAsset(asset));
  },

  /** GET /admin/assets/availability (FN-ADM-ASSET-03) — free or busy until when, and why */
  availability(category: AssetCategory, startDate: string, endDate: string, size?: string): Promise<AssetAvailability[]> {
    if (!env.useMock) return http.get('/admin/assets/availability', { category, startDate, endDate, size: size || undefined });
    if (endDate < startDate) throw new ApiError(400, 'BAD_REQUEST', 'Ngày trả phải sau hoặc bằng ngày nhận');
    const items = db.assets.filter((a) => a.category === category && (!size?.trim() || a.size.toLowerCase() === size.trim().toLowerCase()));
    return delay(
      items.map((a) => {
        const base = { id: a.id, code: a.code, name: a.name, size: a.size };
        if (a.outOfService) return { ...base, available: false, busyUntil: null, conflictReason: 'Đang ngưng dùng để sửa chữa' };
        const r = blocking(a, startDate, endDate);
        if (!r) return { ...base, available: true, busyUntil: null, conflictReason: null };
        const late = r.status === 'PICKED_UP' && r.endDate < todayISO() ? ', khách chưa trả' : '';
        const reason = `${r.clientName ? `Giữ cho ${r.clientName}` : 'Đã giữ'} ${formatDate(r.startDate)} – ${formatDate(r.endDate)}${late}, giặt hấp đến ${formatDate(lockedUntil(r))}`;
        return { ...base, available: false, busyUntil: lockedUntil(r), conflictReason: reason };
      }),
    );
  },

  /** GET /admin/assets/{id}/reservations — not cancelled, newest first */
  ofAsset(assetId: string): Promise<Reservation[]> {
    if (!env.useMock) return http.get(`/admin/assets/${assetId}/reservations`);
    return delay(db.reservations.filter((r) => r.assetId === assetId && r.status !== 'CANCELLED').sort((a, b) => b.startDate.localeCompare(a.startDate)));
  },

  /** GET /admin/assets/reservations?bookingId|contractId — a contract's include its bookings' */
  of(link: { bookingId: string } | { contractId: string }): Promise<Reservation[]> {
    if (!env.useMock) return http.get('/admin/assets/reservations', link);
    // a contract's include what was held for its customer before it existed (CR-30)
    const owner = 'contractId' in link ? db.contracts.find((c) => c.id === link.contractId) : undefined;
    // CR-30: only a running contract lists what was held for its customer
    const phone = owner && ['DRAFT', 'DEPOSITED', 'IN_PROGRESS'].includes(owner.status) ? owner.phone : undefined;
    const ofCustomer = (r: Reservation) => !!phone && !r.contractId && !r.bookingId && db.leads.some((l) => l.id === (r as Reservation & { leadId?: string }).leadId && l.phone === phone);
    const mine = (r: Reservation) => ('bookingId' in link ? r.bookingId === link.bookingId : r.contractId === link.contractId || ofCustomer(r));
    return delay(db.reservations.filter((r) => r.status !== 'CANCELLED' && mine(r)).sort((a, b) => a.startDate.localeCompare(b.startDate)));
  },

  /** GET /admin/assets/handover (FN-ADM-ASSET-04) — what to approve, hand over and take back today */
  handover(): Promise<Handover> {
    if (!env.useMock) return http.get('/admin/assets/handover');
    const today = todayISO();
    const active = db.assets.flatMap((a) => activeOf(a.id, today));
    return delay({
      pending: active.filter((r) => r.status === 'PENDING'),
      toPickup: active.filter((r) => r.status === 'CONFIRMED' && r.startDate <= today && today <= r.endDate),
      toReturn: active.filter((r) => r.status === 'PICKED_UP' && r.endDate === today),
      overdueReturns: active.filter((r) => r.status === 'PICKED_UP' && r.endDate < today),
    });
  },

  /**
   * POST /admin/assets/booking (FN-ADM-ASSET-01) — locks [start, end + cleaning days]; 409 ASSET_NOT_AVAILABLE on overlap or
   * when the item is out of service. Without ASSET_APPROVE it waits as PENDING and the approvers are told.
   */
  async reserve(req: ReserveRequest): Promise<Reservation> {
    if (!env.useMock) return http.post('/admin/assets/booking', req);
    if (req.rentalEndDate < req.rentalStartDate) throw new ApiError(400, 'BAD_REQUEST', 'Ngày trả phải sau hoặc bằng ngày nhận');
    if ([req.bookingId, req.contractId, req.leadId].filter(Boolean).length > 1) throw new ApiError(400, 'BAD_REQUEST', 'Chỉ gắn với một lịch hẹn, một hợp đồng hoặc một khách');
    const asset = db.assets.find((a) => a.id === req.assetId || a.code === req.assetId);
    if (!asset) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy sản phẩm');
    if (asset.outOfService) throw new ApiError(409, 'ASSET_NOT_AVAILABLE', `Trang phục ${asset.code} đang ngưng dùng để sửa chữa.`);
    const busy = blocking(asset, req.rentalStartDate, req.rentalEndDate);
    if (busy) {
      throw new ApiError(409, 'ASSET_NOT_AVAILABLE', `Trang phục ${asset.code} đang vướng lịch bảo dưỡng giặt hấp đến ngày ${formatDate(lockedUntil(busy))}, vui lòng chọn ngày khác hoặc trang phục khác.`);
    }
    const booking = req.bookingId ? db.bookings.find((b) => b.id === req.bookingId) : undefined;
    if (booking?.status === 'CANCELLED') throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Lịch hẹn đã hủy, không giữ đồ được');
    if (req.bookingId && !booking) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy lịch hẹn');
    const lead0 = req.leadId ? db.leads.find((l) => l.id === req.leadId) : undefined;
    // CR-30: a customer with a running contract gets the item on that contract (the demo links them by phone)
    const running = lead0 && [...db.contracts].reverse().find((c) => c.phone === lead0.phone && ['DRAFT', 'DEPOSITED', 'IN_PROGRESS'].includes(c.status));
    const contract = running ?? db.contracts.find((c) => c.id === (req.contractId ?? booking?.contractId));
    if (req.contractId && !contract) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy hợp đồng');
    if (req.contractId && contract?.status === 'CANCELLED') throw new ApiError(409, 'CONTRACT_LOCKED', `Hợp đồng ${contract.contractNumber} đã hủy, không giữ đồ được`);
    const lead = running ? undefined : lead0;
    if (req.leadId && !lead0) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy khách hàng');
    const me = await authApi.me();
    const approved = !!me?.permissions.includes('ASSET_APPROVE');
    const r: Reservation = {
      id: nextId('rs'),
      assetId: asset.id,
      assetCode: asset.code,
      assetName: asset.name,
      bookingId: booking?.id ?? null,
      contractId: contract?.id ?? null,
      contractNumber: contract?.contractNumber ?? null,
      clientName: booking?.clientName ?? (req.contractId || running ? contract?.customerName : lead?.name) ?? null,
      startDate: req.rentalStartDate,
      endDate: req.rentalEndDate,
      lockEndDate: addDays(req.rentalEndDate, asset.maintenanceBufferDays),
      status: approved ? 'CONFIRMED' : 'PENDING',
      createdById: me?.id ?? null,
      pickedUpAt: null,
      pickedUpByName: null,
      returnNote: null,
    };
    // demo-only: remember the customer, so their contract finds the item later (CR-30)
    db.reservations.push(Object.assign(r, { leadId: lead?.id }));
    if (!approved) {
      const approvers = db.users.filter((u) => u.isActive && u.permissions.includes('ASSET_APPROVE')).map((u) => u.id);
      mockNotify('Giữ đồ chờ duyệt ⏳', summary(r), { userIds: approvers, actorId: me?.id });
    }
    return delay(r);
  },

  /** POST /admin/assets/reservations/{id}/approve (ASSET_APPROVE) */
  async approve(id: string): Promise<Reservation> {
    if (!env.useMock) return http.post(`/admin/assets/reservations/${id}/approve`);
    const r = mockReservation(id);
    if (r.status !== 'PENDING') throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Chỉ duyệt được giữ lịch đang chờ duyệt');
    r.status = 'CONFIRMED';
    mockNotify('Giữ đồ đã duyệt ✅', summary(r), { userIds: [r.createdById], actorId: (await authApi.me())?.id });
    return delay(r, 150);
  },

  /** POST /admin/assets/reservations/{id}/cancel — also rejects a pending one; without ASSET_APPROVE only one's own (403) */
  async cancel(id: string, reason?: string): Promise<Reservation> {
    if (!env.useMock) return http.post(`/admin/assets/reservations/${id}/cancel`, { reason });
    const r = mockReservation(id);
    const me = await authApi.me();
    if (!me?.permissions.includes('ASSET_APPROVE') && r.createdById !== me?.id) throw new ApiError(403, 'FORBIDDEN', 'Bạn chỉ hủy được giữ lịch do mình tạo');
    if (!NOT_PICKED_UP.includes(r.status)) throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Chỉ hủy được giữ lịch chưa giao đồ');
    r.status = 'CANCELLED';
    mockNotify('Giữ đồ bị hủy ❌', summary(r) + (reason?.trim() ? ` Lý do: ${reason.trim()}` : ''), { userIds: [r.createdById], actorId: me?.id });
    return delay(r, 150);
  },

  /** POST /admin/assets/reservations/{id}/pickup (FN-ADM-ASSET-04) */
  async pickup(id: string): Promise<Reservation> {
    if (!env.useMock) return http.post(`/admin/assets/reservations/${id}/pickup`);
    const r = mockReservation(id);
    if (r.status !== 'CONFIRMED') throw new ApiError(409, 'INVALID_STATUS_TRANSITION', r.status === 'PENDING' ? 'Giữ lịch đang chờ duyệt' : 'Chỉ giao được đồ đã giữ lịch, chưa giao');
    if (todayISO() < r.startDate) throw new ApiError(409, 'INVALID_STATUS_TRANSITION', `Chưa tới ngày nhận đồ (${formatDate(r.startDate)})`);
    if (assetOf(r).outOfService) throw new ApiError(409, 'ASSET_NOT_AVAILABLE', `Trang phục ${r.assetCode} đang ngưng dùng để sửa chữa.`);
    if (db.reservations.some((x) => x.assetId === r.assetId && x.status === 'PICKED_UP')) throw new ApiError(409, 'INVALID_STATUS_TRANSITION', `Khách trước chưa trả ${r.assetCode}`);
    r.status = 'PICKED_UP';
    r.pickedUpAt = new Date().toISOString();
    r.pickedUpByName = (await authApi.me())?.name ?? null;
    return delay(r, 150);
  },

  /** POST /admin/assets/reservations/{id}/return — cleaning starts from the real date; broken → out of service; warns when the next rental is hit */
  giveBack(id: string, req: ReturnRequest): Promise<Reservation> {
    if (!env.useMock) return http.post(`/admin/assets/reservations/${id}/return`, req);
    const r = mockReservation(id);
    if (r.status !== 'PICKED_UP') throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Chỉ nhận trả được đồ đã giao');
    if (req.returnDate < r.startDate || req.returnDate > todayISO()) throw new ApiError(400, 'BAD_REQUEST', 'Ngày trả phải từ ngày nhận đến hôm nay');
    const asset = assetOf(r);
    const broken = req.condition === 'NEEDS_REPAIR';
    r.status = 'RETURNED';
    r.endDate = req.returnDate;
    r.lockEndDate = addDays(req.returnDate, asset.maintenanceBufferDays);
    r.returnNote = req.note?.trim() || null;
    if (broken) asset.outOfService = true;
    const next = activeOf(asset.id, r.startDate).find((x) => x.id !== r.id && NOT_PICKED_UP.includes(x.status) && (broken || x.startDate <= r.lockEndDate));
    if (next) {
      const what = broken ? 'trả về bị hỏng' : `trả ngày ${formatDate(req.returnDate)}, giặt hấp đến ${formatDate(r.lockEndDate)}`;
      mockNotify('Ảnh hưởng lịch thuê kế tiếp 🚨', `${asset.code} (${asset.name}) ${what}, ảnh hưởng lượt của ${next.clientName ?? '—'} từ ${formatDate(next.startDate)}.`);
    }
    return delay(r, 150);
  },
};
