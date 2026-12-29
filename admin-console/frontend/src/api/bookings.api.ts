import { env } from '@/config/env';
import { isWithin, monthRange, todayISO, weekRange } from '@/lib/date';
import { BOOKING_NEXT_STEPS } from '@/constants/labels';
import { formatDate } from '@/lib/format';
import { releaseMockReservations } from './assets.api';
import { authApi } from './auth.api';
import { ApiError, http } from './http';
import { db, delay, mockNotify, nextId } from './mock/db';
import type { Booking, BookingProgressStatus, CalendarView, Contract, CreateBookingRequest } from '@/types';

const summary = (b: Booking) => `${b.clientName} - ${b.type} lúc ${b.time} ngày ${formatDate(b.date)}.`;
/** CR-33: the notices that hand out the work carry it last, cut at the 500 characters the backend keeps */
const withWork = (b: Booking) => `${summary(b)}${b.description ? ` Việc cần làm: ${b.description}` : ''}`.slice(0, 500);

/** Mock: tells whoever created the booking and whoever is assigned to it */
async function mockNotifyPeople(b: Booking, title: string, description: string) {
  const assigned = db.users.filter((u) => b.assignedStaff.some((s) => s.id === u.staffId)).map((u) => u.id);
  mockNotify(title, description, { userIds: [b.createdById, ...assigned], actorId: (await authApi.me())?.id });
}

/** Mock: a cancelled contract cancels its bookings from today on that haven't started (CR-21) */
export async function cancelMockBookings(contract: Contract) {
  for (const b of db.bookings) {
    if (b.contractId !== contract.id || b.date < todayISO() || (b.status !== 'UPCOMING' && b.status !== 'CONFIRMED')) continue;
    b.status = 'CANCELLED';
    releaseMockReservations((r) => r.bookingId === b.id);
    await mockNotifyPeople(b, 'Lịch hẹn đã hủy ❌', `${summary(b)} Hợp đồng ${contract.contractNumber} đã hủy.`);
  }
}

/** Mock: the bookings the signed-in account may see, by date and time (CR-26) */
export async function visibleMockBookings(): Promise<Booking[]> {
  const me = await authApi.me();
  const seesAll = me?.permissions.includes('BOOKING_VIEW_ALL');
  return db.bookings
    .filter((b) => seesAll || b.assignedStaff.some((s) => s.id === me?.staffId) || (!!me && b.createdById === me.id))
    .sort((a, b) => (a.date + a.time).localeCompare(b.date + b.time));
}

export const bookingsApi = {
  /** GET /admin/bookings/calendar?view&date&staffId (FN-ADM-CAL-01) — cancelled bookings are hidden; without BOOKING_VIEW_ALL only the caller's own */
  async getCalendar(view: CalendarView, date: string, staffId?: string): Promise<Booking[]> {
    if (!env.useMock) return http.get('/admin/bookings/calendar', { view, date, staffId });

    const range: [string, string] = view === 'day' ? [date, date] : view === 'week' ? weekRange(date) : monthRange(date);
    const all = (await authApi.me())?.permissions.includes('BOOKING_VIEW_ALL');
    const result = (await visibleMockBookings())
      .filter((b) => isWithin(b.date, range) && b.status !== 'CANCELLED')
      .filter((b) => !all || !staffId || b.assignedStaff.some((x) => x.id === staffId));
    return delay(result);
  },

  /** POST /admin/bookings (FN-ADM-CAL-02) — rejects with 409 STAFF_SCHEDULE_CONFLICT; a contract fills phone and package; an approver's booking starts CONFIRMED */
  async create(req: CreateBookingRequest): Promise<Booking> {
    if (!env.useMock) return http.post('/admin/bookings', req);

    if (req.eventDate < todayISO()) throw new ApiError(400, 'BAD_REQUEST', 'Ngày hẹn không được ở trong quá khứ');
    const conflict = db.bookings.find(
      (b) => b.status !== 'CANCELLED' && b.date === req.eventDate && b.time === req.eventTime && b.assignedStaff.some((s) => req.staffIds.includes(s.id)),
    );
    if (conflict) {
      const names = conflict.assignedStaff.filter((s) => req.staffIds.includes(s.id)).map((s) => s.name).join(', ');
      throw new ApiError(409, 'STAFF_SCHEDULE_CONFLICT', `Nhân sự ${names} đã có lịch vào khung giờ này.`);
    }
    const contract = req.contractId ? db.contracts.find((c) => c.id === req.contractId) : undefined;
    if (req.contractId && !contract) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy hợp đồng');
    if (contract?.status === 'CANCELLED') throw new ApiError(409, 'CONTRACT_LOCKED', `Hợp đồng ${contract.contractNumber} đã hủy, không đặt lịch được`);

    // One of the contract's packages (CR-14); left empty, the only one, or none when there are several
    const line = contract?.items.find((i) => (req.servicePackageId ? i.servicePackageId === req.servicePackageId : contract.items.length === 1));
    if (contract && req.servicePackageId && !line) throw new ApiError(400, 'BAD_REQUEST', 'Gói dịch vụ không thuộc hợp đồng này');
    const pkg = contract ? undefined : db.packages.find((p) => p.id === req.servicePackageId);
    const me = await authApi.me();
    const approved = !!me?.permissions.includes('BOOKING_APPROVE');
    const booking: Booking = {
      id: nextId('bk'),
      date: req.eventDate,
      time: req.eventTime,
      clientName: req.clientName,
      phone: req.phone || contract?.phone,
      type: req.type,
      venueAddress: req.venueAddress,
      packageName: pkg?.name ?? line?.packageName ?? '—',
      status: approved ? 'CONFIRMED' : 'UPCOMING',
      assignedStaff: db.staff.filter((s) => req.staffIds.includes(s.id)).map((s) => ({ id: s.id, name: s.name, role: s.position })),
      contractId: contract?.id ?? null,
      contractNumber: contract?.contractNumber ?? null,
      createdById: me?.id ?? null,
      description: req.description?.trim() || null,
    };
    db.bookings.push(booking);
    if (approved) {
      mockNotify('Lịch hẹn mới 📅', withWork(booking));
    } else {
      const approvers = db.users.filter((u) => u.isActive && u.permissions.includes('BOOKING_APPROVE')).map((u) => u.id);
      mockNotify('Lịch hẹn chờ duyệt ⏳', withWork(booking), { userIds: approvers, actorId: me?.id });
    }
    return delay(booking);
  },

  /**
   * PATCH /admin/bookings/{id}/status (FN-ADM-CAL-04) — 409 INVALID_STATUS_TRANSITION outside §1.6; the first booking
   * of an effective contract going IN_PROGRESS starts the contract. Staff scoping (403: not assigned, or the booking still waits for a manager's approval — CR-26) is enforced by the backend.
   */
  async updateStatus(id: string, status: BookingProgressStatus): Promise<Booking> {
    if (!env.useMock) return http.patch(`/admin/bookings/${id}/status`, { status });

    const booking = db.bookings.find((b) => b.id === id);
    if (!booking) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy lịch hẹn');
    if (!BOOKING_NEXT_STEPS[booking.status].some((s) => s.status === status)) {
      throw new ApiError(409, 'INVALID_STATUS_TRANSITION', `Không thể chuyển lịch hẹn từ trạng thái ${booking.status} sang ${status}`);
    }
    if (booking.status === 'UPCOMING') await mockNotifyPeople(booking, 'Lịch hẹn đã duyệt ✅', withWork(booking));
    booking.status = status;
    const contract = db.contracts.find((c) => c.id === booking.contractId);
    if (status === 'IN_PROGRESS' && contract?.status === 'DEPOSITED') contract.status = 'IN_PROGRESS';
    return delay(booking, 150);
  },

  /** POST /admin/bookings/{id}/reject (FN-ADM-CAL-05) — only while it waits for approval, else 409; the reason reaches its creator and assigned staff */
  async reject(id: string, reason: string): Promise<Booking> {
    if (!env.useMock) return http.post(`/admin/bookings/${id}/reject`, { reason });

    const booking = db.bookings.find((b) => b.id === id);
    if (!booking) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy lịch hẹn');
    if (!reason.trim()) throw new ApiError(400, 'BAD_REQUEST', 'Cần nhập lý do');
    if (booking.status !== 'UPCOMING') throw new ApiError(409, 'INVALID_STATUS_TRANSITION', 'Chỉ từ chối được lịch hẹn đang chờ duyệt');
    booking.status = 'CANCELLED';
    releaseMockReservations((r) => r.bookingId === booking.id);
    await mockNotifyPeople(booking, 'Lịch hẹn bị từ chối ❌', `${summary(booking)} Lý do: ${reason.trim()}`);
    return delay(booking, 150);
  },
};
