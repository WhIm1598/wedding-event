import { env } from '@/config/env';
import { CONTRACT_INCOME_CATEGORY, REFUND_CATEGORY } from '@/constants/labels';
import { todayISO } from '@/lib/date';
import { formatDate, formatLinePrice, formatVND, lineAmount } from '@/lib/format';
import { releaseMockReservations } from './assets.api';
import { authApi } from './auth.api';
import { cancelMockBookings, visibleMockBookings } from './bookings.api';
import { financialsApi } from './financials.api';
import { ApiError, http } from './http';
import { addContractEvent, db, delay, mockNotify, nextId, syncCustomerStage, toContractItem } from './mock/db';
import type {
  CancelContractRequest,
  Contract,
  ContractDetail,
  ContractItem,
  ContractPaymentRequest,
  CreateContractRequest,
  PublicContract,
  ShareResult,
  UpdateContractRequest,
} from '@/types';

export const contractsApi = {
  /** GET /admin/contracts */
  list(): Promise<Contract[]> {
    if (!env.useMock) return http.get('/admin/contracts');
    return delay(db.contracts.map(withAssignee));
  },

  /** GET /admin/contracts/{id} — with the customer's payments and the history, newest first (CR-21), and its sessions (CR-15) */
  async get(id: string): Promise<ContractDetail> {
    if (!env.useMock) return http.get(`/admin/contracts/${id}`);
    return delay({
      contract: withAssignee(mockContract(id)),
      version: 0, // the in-memory db has one user, so nothing changes behind their back
      acceptedAt: db.acceptedAt[id] ?? null,
      shareExpiresAt: Object.values(db.shareLinks).find((l) => l.contractId === id)?.expiresAt ?? null,
      payments: db.transactions
        .filter((t) => t.contractId === id && (t.type === 'INCOME' || t.category === REFUND_CATEGORY))
        .reverse()
        .sort((a, b) => b.transactionDate.localeCompare(a.transactionDate))
        .map((t) => ({ code: t.code, transactionDate: t.transactionDate, type: t.type, amount: t.amount, description: t.description, recordedBy: t.recordedBy ?? null })),
      history: db.contractEvents.filter((e) => e.contractId === id).reverse(),
      bookings: (await visibleMockBookings()).filter((b) => b.contractId === id),
    });
  },

  /** POST /admin/contracts — a deposit makes it effective and moves the customer to IN_PROGRESS (FN-ADM-CRM-03) */
  async create(req: CreateContractRequest): Promise<Contract> {
    if (!env.useMock) return http.post('/admin/contracts', req);
    if (req.eventDate < todayISO()) throw new ApiError(400, 'BAD_REQUEST', 'Ngày cưới không được trước ngày hôm nay');
    const items = mockItems(req.items, []);
    const totalAmount = sumOf(items);
    if (req.depositAmount > totalAmount) throw new ApiError(400, 'DEPOSIT_EXCEEDS_TOTAL', 'Tiền cọc không được lớn hơn tổng giá trị hợp đồng');
    const id = nextId('hd');
    const contract: Contract = {
      id,
      contractNumber: id.toUpperCase(),
      customerName: req.customerName,
      phone: req.phone,
      hasZalo: true,
      items,
      totalAmount,
      paidAmount: 0,
      remainingAmount: totalAmount,
      contractDate: todayISO(),
      eventDate: req.eventDate,
      customerAddress: req.customerAddress.trim(),
      status: 'DRAFT',
      notes: req.notes,
      deliveredAt: null,
    };
    db.contracts.unshift(contract);
    addContractEvent(id, `Tạo hợp đồng: ${describe(items)}, tổng ${formatVND(totalAmount)}`, await actorName());
    if (req.depositAmount > 0) {
      await contractsApi.pay(contract, {
        amount: req.depositAmount,
        transactionDate: todayISO(),
        description: `Thanh toán cọc hợp đồng ${contract.contractNumber} - ${contract.customerName}`,
      });
    }
    return delay(contract);
  },

  /** PUT /admin/contracts/{id} — everything until it is completed or cancelled; a total below the paid amount needs the exact refund (CR-21) */
  async update(id: string, req: UpdateContractRequest): Promise<Contract> {
    if (!env.useMock) return http.put(`/admin/contracts/${id}`, req);
    const c = mockContract(id);
    if (c.status === 'COMPLETED' || c.status === 'CANCELLED') {
      throw new ApiError(409, 'CONTRACT_LOCKED', 'Hợp đồng đã hoàn thành hoặc đã hủy, không sửa được');
    }
    const items = mockItems(req.items, c.items);
    const totalAmount = sumOf(items);
    const refund = Math.max(0, c.paidAmount - totalAmount);
    if (refund !== req.refundAmount) {
      throw new ApiError(409, 'REFUND_NOT_CONFIRMED', `Số tiền cần hoàn cho khách là ${formatVND(refund)}, vui lòng xác nhận lại`);
    }

    const next = { customerName: req.customerName.trim(), phone: req.phone, customerAddress: req.customerAddress.trim(), eventDate: req.eventDate };
    const changes: string[] = [];
    const compare = (label: string, before: string | null, after: string) => before !== after && changes.push(`${label}: ${before || '(trống)'} → ${after}`);
    compare('Tên khách', c.customerName, next.customerName);
    compare('SĐT', c.phone, next.phone);
    compare('Địa chỉ', c.customerAddress, next.customerAddress);
    compare('Ngày cưới', c.eventDate && formatDate(c.eventDate), formatDate(next.eventDate));
    if ((c.notes ?? '') !== (req.notes ?? '').trim()) changes.push('Ghi chú đã sửa');
    compare('Gói', describe(c.items), describe(items));
    compare('Tổng', formatVND(c.totalAmount), formatVND(totalAmount));

    Object.assign(c, next, { items, totalAmount, remainingAmount: totalAmount - c.paidAmount, notes: req.notes?.trim() || undefined });
    if (refund > 0) {
      await mockRefund(c, refund, `Hoàn tiền do đổi gói hợp đồng ${c.contractNumber} - ${c.customerName}`);
      changes.push(`hoàn khách ${formatVND(refund)}`);
    }
    if (c.remainingAmount === 0 && c.deliveredAt) c.status = 'COMPLETED';
    if (changes.length) {
      if (db.acceptedAt[id]) {
        delete db.acceptedAt[id];
        changes.push('khách cần đồng ý lại');
      }
      dropLinks(id); // a page the customer still has open must not agree to terms they haven't seen
      addContractEvent(id, `Sửa hợp đồng. ${changes.join('; ')}`, await actorName());
      syncCustomerStage(c);
    }
    return delay(c);
  },

  /** POST /admin/contracts/{id}/payments — the cash book's rules without access to the cash book (CR-21) */
  async pay(contract: Contract, req: ContractPaymentRequest): Promise<Contract> {
    if (!env.useMock) return http.post(`/admin/contracts/${contract.id}/payments`, req);
    await financialsApi.create({ ...req, type: 'INCOME', category: CONTRACT_INCOME_CATEGORY, contractId: contract.id });
    return delay(mockContract(contract.id), 0);
  },

  /** POST /admin/contracts/{id}/cancel — refunds, cancels the bookings to come, revokes the link, may lose the customer (CR-21) */
  async cancel(id: string, req: CancelContractRequest): Promise<Contract> {
    if (!env.useMock) return http.post(`/admin/contracts/${id}/cancel`, req);
    const c = mockContract(id);
    if (!req.reason.trim()) throw new ApiError(400, 'BAD_REQUEST', 'Cần nhập lý do');
    if (req.refundAmount > c.paidAmount) {
      throw new ApiError(400, 'REFUND_EXCEEDS_PAID', `Số tiền hoàn không được lớn hơn số khách đã trả (${formatVND(c.paidAmount)})`);
    }
    if (c.status === 'COMPLETED' || c.status === 'CANCELLED') {
      throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Không hủy được hợp đồng đã hoàn thành hoặc đã hủy');
    }
    if (req.refundAmount > 0) await mockRefund(c, req.refundAmount, `Hoàn tiền do hủy hợp đồng ${c.contractNumber} - ${c.customerName}`);
    c.status = 'CANCELLED';
    c.remainingAmount = 0;
    dropLinks(id);
    await cancelMockBookings(c);
    // held for the contract itself; its bookings' went with them above
    releaseMockReservations((r) => r.contractId === id && !r.bookingId);
    syncCustomerStage(c);
    const outcome = `Lý do: ${req.reason.trim()}. Hoàn khách ${formatVND(req.refundAmount)}`;
    addContractEvent(id, `Hủy hợp đồng. ${outcome}`, await actorName());
    mockNotify('Hợp đồng đã hủy ❌', `Hợp đồng ${c.contractNumber} của ${c.customerName} đã hủy. ${outcome}.`);
    return delay(c);
  },

  /** POST /admin/contracts/{id}/deliver (FN-ADM-CONTR-02) — completes it when paid in full, otherwise keeps the debt */
  async deliver(contract: Contract): Promise<Contract> {
    if (!env.useMock) return http.post(`/admin/contracts/${contract.id}/deliver`);
    const c = db.contracts.find((x) => x.id === contract.id)!;
    if ((c.status !== 'DEPOSITED' && c.status !== 'IN_PROGRESS') || c.deliveredAt) {
      throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Chỉ xác nhận bàn giao được hợp đồng đã đặt cọc và chưa bàn giao');
    }
    c.deliveredAt = new Date().toISOString();
    if (c.remainingAmount === 0) c.status = 'COMPLETED';
    addContractEvent(c.id, `Xác nhận bàn giao${c.remainingAmount ? `, còn nợ ${formatVND(c.remainingAmount)}` : ''}`, await actorName());
    syncCustomerStage(c);
    return delay(c);
  },

  /** GET /admin/contracts/{id}/export-pdf — A4 PDF binary */
  async exportPdf(contract: Contract): Promise<void> {
    if (env.useMock) return delay(undefined, 500);
    const blob = await http.download(`/admin/contracts/${contract.id}/export-pdf`);
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${contract.contractNumber}.pdf`;
    a.click();
    URL.revokeObjectURL(url);
  },

  /** POST /admin/contracts/{id}/share-zalo — ZNS with a new 30-day public link through the studio's Zalo OA */
  shareZalo(contract: Contract, phoneNumber?: string): Promise<ShareResult> {
    if (!env.useMock) return http.post(`/admin/contracts/${contract.id}/share-zalo`, phoneNumber ? { phoneNumber } : {});
    if (mockContract(contract.id).status === 'CANCELLED') throw new ApiError(409, 'CONTRACT_LOCKED', 'Hợp đồng đã hủy, không gửi cho khách được');
    const phone = phoneNumber || contract.phone;
    if (!phoneNumber && !contract.hasZalo) throw new ApiError(400, 'ZALO_NOT_AVAILABLE', 'Khách chưa có Zalo, vui lòng nhập số Zalo khác');
    if (!/^0(3|5|7|8|9)[0-9]{8}$/.test(phone)) throw new ApiError(400, 'BAD_REQUEST', 'Số điện thoại không hợp lệ');
    if (!db.zaloOa.configured) throw new ApiError(400, 'ZALO_OA_NOT_CONFIGURED', 'Studio chưa kết nối Zalo OA (Cài đặt → Zalo OA)');
    dropLinks(contract.id);
    const token = `mock-${Math.random().toString(36).slice(2, 12)}`;
    const expiresAt = new Date(Date.now() + 30 * 86_400_000).toISOString();
    db.shareLinks[token] = { contractId: contract.id, expiresAt };
    return delay({ sentTo: maskPhone(phone), publicUrl: `${window.location.origin}/c/${token}`, shareExpiresAt: expiresAt }, 500);
  },

  /** POST /admin/contracts/{id}/revoke-link (FN-PUB-CONTR-01) */
  revokeLink(contract: Contract): Promise<void> {
    if (!env.useMock) return http.post(`/admin/contracts/${contract.id}/revoke-link`);
    dropLinks(contract.id);
    return delay(undefined);
  },
};

const actorName = async () => (await authApi.me())?.name ?? null;

function mockContract(id: string): Contract {
  const contract = db.contracts.find((c) => c.id === id);
  if (!contract) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy hợp đồng');
  return contract;
}

/** CR-32: who looks after the customer; the demo links contract and customer by phone, newest customer first */
function withAssignee(c: Contract): Contract {
  const lead = [...db.leads].reverse().find((l) => l.phone === c.phone);
  return { ...c, assigneeName: db.staff.find((s) => s.id === lead?.assigneeId)?.name ?? null };
}

const sumOf = (items: ContractItem[]) => items.reduce((sum, i) => sum + i.amount, 0);
const describe = (items: ContractItem[]) => items.map((i) => `${i.packageName} (${formatLinePrice(i)})`).join(', ');

/** Lines for a package the contract already has keep the agreed name and benefits, like the backend */
function mockItems(lines: CreateContractRequest['items'], current: ContractItem[]): ContractItem[] {
  const agreed = [...current];
  const items = lines.map(({ servicePackageId, unitPrice, discountPercent = 0 }) => {
    if (!Number.isInteger(discountPercent) || discountPercent < 0 || discountPercent > 100) {
      throw new ApiError(400, 'BAD_REQUEST', 'Giảm giá là số nguyên từ 0 đến 100%');
    }
    const index = agreed.findIndex((i) => i.servicePackageId === servicePackageId);
    if (index >= 0) return { ...agreed.splice(index, 1)[0], unitPrice, discountPercent, amount: lineAmount(unitPrice, discountPercent) };
    const pkg = db.packages.find((p) => p.id === servicePackageId);
    if (!pkg) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy gói dịch vụ');
    return toContractItem(pkg, unitPrice, discountPercent);
  });
  if (sumOf(items) === 0) throw new ApiError(400, 'BAD_REQUEST', 'Tổng giá trị hợp đồng phải lớn hơn 0');
  return items;
}

async function mockRefund(c: Contract, amount: number, description: string) {
  await financialsApi.create({ type: 'EXPENSE', amount, category: REFUND_CATEGORY, description, contractId: c.id, transactionDate: todayISO() });
  c.paidAmount -= amount;
  c.remainingAmount = c.totalAmount - c.paidAmount;
}

const maskPhone = (phone: string) => `${phone.slice(0, 4)}***${phone.slice(-3)}`;

/** Sharing again replaces the link, like the backend (only a hash is stored there) */
const dropLinks = (contractId: string) =>
  Object.keys(db.shareLinks).forEach((t) => {
    if (db.shareLinks[t].contractId === contractId) delete db.shareLinks[t];
  });

function mockShared(token: string): Contract {
  const link = db.shareLinks[token];
  const contract = link && link.expiresAt > new Date().toISOString() ? db.contracts.find((c) => c.id === link.contractId) : undefined;
  if (!contract) throw new ApiError(410, 'SHARE_LINK_EXPIRED', 'Link đã hết hạn, vui lòng liên hệ studio');
  return contract;
}

const INSTALLMENTS: Array<[string, number]> = [
  ['Đợt 1: Đặt cọc khi ký hợp đồng', 30],
  ['Đợt 2: Thanh toán vào ngày chụp / ngày cưới', 50],
  ['Đợt 3: Thanh toán khi nhận album & ảnh hoàn thiện', 20],
];

function toPublic(c: Contract): PublicContract {
  const sessions = db.bookings
    .filter((b) => b.contractId === c.id && b.status !== 'CANCELLED')
    .sort((a, b) => (a.date + a.time).localeCompare(b.date + b.time))
    .map((b) => ({ date: b.date, time: b.time, type: b.type, address: b.venueAddress ?? null, status: b.status }));
  return {
    contractNumber: c.contractNumber,
    studio: { name: db.settings.name, address: db.settings.address, bankInfo: db.settings.bankInfo, logo: db.settings.logo },
    customerName: c.customerName,
    phone: maskPhone(c.phone),
    items: c.items.map(({ servicePackageId: _, ...item }) => item),
    totalAmount: c.totalAmount,
    paidAmount: c.paidAmount,
    remainingAmount: c.remainingAmount,
    installments: INSTALLMENTS.map(([label, percent]) => ({ label, percent, amount: Math.round((c.totalAmount * percent) / 100) })),
    eventDate: c.eventDate ?? sessions[0]?.date ?? null,
    status: c.status,
    acceptedAt: db.acceptedAt[c.id] ?? null,
    sessions,
  };
}

/** The customer's page behind the Zalo link (FN-PUB-CONTR-01); no login */
export const publicContractsApi = {
  /** GET /public/contracts/{token} */
  async get(token: string): Promise<PublicContract> {
    if (!env.useMock) return http.get(`/public/contracts/${encodeURIComponent(token)}`);
    return delay(toPublic(mockShared(token)));
  },

  /** GET /public/contracts/{token}/pdf */
  async downloadPdf(token: string, contractNumber: string): Promise<void> {
    if (env.useMock) return delay(undefined, 500);
    const blob = await http.download(`/public/contracts/${encodeURIComponent(token)}/pdf`);
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${contractNumber}.pdf`;
    a.click();
    URL.revokeObjectURL(url);
  },

  /** POST /public/contracts/{token}/accept — recorded once */
  async accept(token: string): Promise<PublicContract> {
    if (!env.useMock) return http.post(`/public/contracts/${encodeURIComponent(token)}/accept`);
    const c = mockShared(token);
    if (!db.acceptedAt[c.id]) {
      db.acceptedAt[c.id] = new Date().toISOString();
      addContractEvent(c.id, `Khách đồng ý hợp đồng qua link, tổng ${formatVND(c.totalAmount)}`, null);
    }
    return delay(toPublic(c));
  },
};
