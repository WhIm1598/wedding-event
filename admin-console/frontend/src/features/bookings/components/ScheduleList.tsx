import { CalendarDays, Camera, ClipboardList, Clock, FileText, Heart, MapPin, Package, Shirt, Users } from 'lucide-react';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { EmptyState, ErrorState, Spinner } from '@/components/ui/States';
import { BOOKING_NEXT_STEPS, BOOKING_STATUS } from '@/constants/labels';
import { monthRange, weekRange } from '@/lib/date';
import { formatDate, splitTime12h } from '@/lib/format';
import type { Booking, BookingProgressStatus, CalendarView, Contract } from '@/types';

interface Props {
  view: CalendarView;
  selectedDate: string;
  bookings: Booking[];
  /** Contracts whose wedding day is in the period (CR-15) */
  weddings: Contract[];
  onOpenContract: (id: string) => void;
  /** "Trang phục & thiết bị" of a booking (CR-27) */
  onOpenItems: (booking: Booking) => void;
  loading: boolean;
  error?: Error;
  onRetry: () => void;
  /** Omitted without BOOKING_CREATE */
  onCreate?: () => void;
  /** FN-ADM-CAL-04; the id of the booking being saved disables its buttons */
  onStatusChange: (booking: Booking, status: BookingProgressStatus) => void;
  /** FN-ADM-CAL-05, offered on pending bookings with BOOKING_APPROVE */
  onReject: (booking: Booking) => void;
  savingId?: string;
  /** BOOKING_APPROVE: approves and moves any booking; others move only their assigned ones, once approved (CR-26) */
  canApprove: boolean;
  /** The signed-in account, to mark bookings a staff member created without being assigned */
  userId?: string;
  staffId?: string | null;
}

const titleFor = (view: CalendarView, date: string): string => {
  if (view === 'day') return `Lịch trình ngày ${formatDate(date)}`;
  const [start, end] = view === 'week' ? weekRange(date) : monthRange(date);
  return `Lịch trình ${view === 'week' ? 'tuần' : 'tháng'} ${formatDate(start)} – ${formatDate(end)}`;
};

export function ScheduleList({ view, selectedDate, bookings, weddings, onOpenContract, onOpenItems, loading, error, onRetry, onCreate, onStatusChange, onReject, savingId, canApprove, userId, staffId }: Props) {
  // Stable sort: a day starts with its weddings, then its bookings by time
  const rows = [...weddings.map((w) => ({ date: w.eventDate!, wedding: w })), ...bookings.map((b) => ({ date: b.date, booking: b }))].sort((a, b) => a.date.localeCompare(b.date));
  return (
    <Card className="flex-1 overflow-hidden flex flex-col">
      <div className="border-b border-slate-200 p-6 bg-slate-50 flex items-center gap-3">
        <CalendarDays className="text-rose-600" size={24} />
        <div>
          <h3 className="text-lg font-bold text-slate-900">{titleFor(view, selectedDate)}</h3>
          {!error && <p className="text-sm text-slate-500">{bookings.length} công việc được xếp lịch{weddings.length > 0 && ` • ${weddings.length} ngày cưới`}</p>}
        </div>
      </div>

      <div className="p-6 overflow-y-auto flex-1 bg-slate-50/50">
        {loading ? (
          <Spinner />
        ) : error ? (
          <ErrorState error={error} onRetry={onRetry} />
        ) : rows.length === 0 ? (
          <EmptyState
            icon={<Clock size={48} className="text-slate-200" />}
            message="Không có lịch trình nào trong khoảng thời gian này."
            action={
              onCreate && (
                <button onClick={onCreate} className="text-rose-600 font-medium hover:underline text-sm">
                  + Thêm lịch mới ngay
                </button>
              )
            }
          />
        ) : (
          <div className="space-y-4">
            {rows.map((row) =>
              'wedding' in row ? (
                <WeddingCard key={`w-${row.wedding.id}`} contract={row.wedding} showDate={view !== 'day'} onOpen={() => onOpenContract(row.wedding.id)} />
              ) : (
                <BookingCard
                  key={row.booking.id}
                  booking={row.booking}
                  onOpenContract={onOpenContract}
                  onOpenItems={() => onOpenItems(row.booking)}
                  showDate={view !== 'day'}
                  saving={savingId === row.booking.id}
                  canApprove={canApprove}
                  assignedToMe={row.booking.assignedStaff.some((s) => s.id === staffId)}
                  createdByMe={!!userId && row.booking.createdById === userId}
                  onStatusChange={(status) => onStatusChange(row.booking, status)}
                  onReject={() => onReject(row.booking)}
                />
              ),
            )}
          </div>
        )}
      </div>
    </Card>
  );
}

/** The wedding day itself, shown even before any session is scheduled (CR-15) */
function WeddingCard({ contract, showDate, onOpen }: { contract: Contract; showDate: boolean; onOpen: () => void }) {
  return (
    <button onClick={onOpen} className="w-full flex items-center gap-3 p-4 rounded-xl border border-violet-200 bg-violet-50 text-left hover:shadow-md transition-shadow">
      <Heart size={20} className="text-violet-600 shrink-0" />
      <span className="flex-1 min-w-0">
        <span className="block font-bold text-slate-900">Ngày cưới: {contract.customerName}</span>
        <span className="block text-sm text-violet-700">
          {showDate && `${formatDate(contract.eventDate!)} • `}
          {contract.contractNumber}
        </span>
      </span>
    </button>
  );
}

interface CardProps {
  booking: Booking;
  onOpenContract: (id: string) => void;
  onOpenItems: () => void;
  showDate: boolean;
  saving: boolean;
  onStatusChange: (status: BookingProgressStatus) => void;
  onReject: () => void;
  canApprove: boolean;
  assignedToMe: boolean;
  createdByMe: boolean;
}

function BookingCard({ booking, onOpenContract, onOpenItems, showDate, saving, onStatusChange, onReject, canApprove, assignedToMe, createdByMe }: CardProps) {
  const t = splitTime12h(booking.time);
  const status = BOOKING_STATUS[booking.status];
  const pending = !canApprove && booking.status === 'UPCOMING';
  const createdByMeOnly = !canApprove && createdByMe && !assignedToMe;
  // The backend answers 403 otherwise (FN-ADM-CAL-04)
  const nextSteps = pending || !(canApprove || assignedToMe) ? [] : BOOKING_NEXT_STEPS[booking.status];
  return (
    <div className={`flex flex-col md:flex-row gap-4 md:gap-6 p-4 rounded-xl border hover:shadow-md transition-shadow bg-white relative overflow-hidden ${createdByMeOnly ? 'border-dashed border-slate-400' : 'border-slate-200'}`}>
      <div className="absolute left-0 top-0 bottom-0 w-1 bg-rose-500" />
      <div className="md:w-32 shrink-0 flex flex-col justify-center items-center p-3 bg-slate-50 rounded-lg border border-slate-100">
        {showDate && <span className="text-[11px] text-rose-600 font-bold">{formatDate(booking.date)}</span>}
        <span className="text-lg text-slate-900 font-bold">{t.time}</span>
        <span className="text-xs text-slate-500 mt-1 font-medium">{t.period}</span>
      </div>
      <div className="flex-1 flex flex-col justify-center">
        <div className="flex items-start justify-between gap-2">
          <div>
            <h4 className="text-base font-bold text-slate-900">Khách: {booking.clientName}</h4>
            <p className="text-sm text-rose-600 font-medium flex items-center mt-1">
              <Camera size={14} className="mr-1" /> {booking.type}
            </p>
          </div>
          <div className="flex flex-col items-end gap-1">
            <Badge variant={status.variant}>{status.label}</Badge>
            {createdByMeOnly && <span className="text-[11px] text-slate-500">Do bạn tạo</span>}
          </div>
        </div>
        <div className="mt-4 pt-3 border-t border-slate-100 flex flex-wrap gap-4 text-sm text-slate-500">
          <span className="flex items-center">
            <Users size={14} className="mr-1.5" /> Phụ trách: <strong className="ml-1">{booking.assignedStaff.map((s) => s.name).join(', ') || '—'}</strong>
          </span>
          <span className="flex items-center">
            <Package size={14} className="mr-1.5" /> Gói DV: {booking.packageName}
          </span>
          {booking.venueAddress && (
            <span className="flex items-center">
              <MapPin size={14} className="mr-1.5" /> {booking.venueAddress}
            </span>
          )}
          {booking.description && (
            <span className="flex items-start basis-full whitespace-pre-line break-words">
              <ClipboardList size={14} className="mr-1.5 mt-0.5 shrink-0" /> {booking.description}
            </span>
          )}
          {booking.contractId && (
            <button onClick={() => onOpenContract(booking.contractId!)} className="flex items-center text-rose-600 font-medium hover:underline">
              <FileText size={14} className="mr-1.5" /> {booking.contractNumber}
            </button>
          )}
          <button onClick={onOpenItems} className="flex items-center text-rose-600 font-medium hover:underline">
            <Shirt size={14} className="mr-1.5" /> Trang phục & thiết bị
          </button>
        </div>
        {pending && <p className="mt-3 text-sm text-amber-700">Chờ duyệt</p>}
        {nextSteps.length > 0 && (
          // Large touch targets: staff update the status on their phone during the shoot (FN-ADM-CAL-04)
          <div className="mt-3 flex flex-wrap gap-2">
            {nextSteps.map((step, i) => (
              <Button
                key={step.status}
                variant={i === 0 ? 'primary' : 'outline'}
                className="px-5 py-3"
                loading={saving && i === 0}
                disabled={saving}
                onClick={() => onStatusChange(step.status)}
              >
                {step.label}
              </Button>
            ))}
            {booking.status === 'UPCOMING' && (
              <Button variant="ghost" className="px-5 py-3 text-rose-600" disabled={saving} onClick={onReject}>
                Từ chối
              </Button>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
