import { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { bookingsApi } from '@/api/bookings.api';
import { contractsApi } from '@/api/contracts.api';
import { errorMessage } from '@/api/http';
import { useAsync } from '@/hooks/useAsync';
import { useToast } from '@/contexts/ToastContext';
import { useAuth } from '@/contexts/AuthContext';
import { Button } from '@/components/ui/Button';
import { PageHeader } from '@/components/ui/PageHeader';
import { BOOKING_STATUS } from '@/constants/labels';
import { isWithin, monthRange, todayISO, weekRange } from '@/lib/date';
import { cn } from '@/lib/cn';
import type { Booking, BookingProgressStatus, CalendarView } from '@/types';
import { ContractDetailPanel } from '@/features/contracts/ContractDetailPanel';
import { MonthCalendar } from './components/MonthCalendar';
import { ScheduleList } from './components/ScheduleList';
import { CreateBookingModal } from './components/CreateBookingModal';
import { RejectBookingModal } from './components/RejectBookingModal';
import { Modal } from '@/components/ui/Modal';
import { ReservationsSection } from '@/features/assets/components/ReservationsSection';

const VIEWS: Array<{ id: CalendarView; label: string }> = [
  { id: 'day', label: 'Ngày' },
  { id: 'week', label: 'Tuần' },
  { id: 'month', label: 'Tháng' },
];

export function BookingsPage() {
  const showToast = useToast();
  const { user, can } = useAuth();
  const [params, setParams] = useSearchParams();
  const [selectedDate, setSelectedDate] = useState(todayISO());
  const [view, setView] = useState<CalendarView>('day');
  const canCreate = can('BOOKING_CREATE');
  const isCreateOpen = canCreate && params.get('create') === '1';
  const setCreateOpen = (open: boolean) => setParams(open ? { create: '1' } : {}, { replace: true });

  // Without BOOKING_VIEW_ALL the API returns only the caller's own bookings.
  const schedule = useAsync(() => bookingsApi.getCalendar(view, selectedDate), [view, selectedDate]);
  const month = useAsync(() => bookingsApi.getCalendar('month', selectedDate), [selectedDate.slice(0, 7)]);
  const bookedDates = useMemo(() => new Set((month.data ?? []).map((b) => b.date)), [month.data]);

  // CR-15: the wedding day of every contract is marked, even with nothing scheduled yet
  const contracts = useAsync(() => contractsApi.list());
  const weddings = (contracts.data ?? []).filter((c) => c.eventDate && c.status !== 'CANCELLED');
  const weddingDates = new Set(weddings.map((c) => c.eventDate!));
  const range: [string, string] = view === 'day' ? [selectedDate, selectedDate] : view === 'week' ? weekRange(selectedDate) : monthRange(selectedDate);
  const [openContractId, setOpenContractId] = useState<string>();

  const reload = () => {
    schedule.reload();
    month.reload();
    contracts.reload();
  };

  const [rejecting, setRejecting] = useState<Booking>();
  const [itemsOf, setItemsOf] = useState<Booking>();
  const [savingId, setSavingId] = useState<string>();
  const changeStatus = async (booking: Booking, status: BookingProgressStatus) => {
    setSavingId(booking.id);
    try {
      const updated = await bookingsApi.updateStatus(booking.id, status);
      schedule.setData((prev) => prev?.map((b) => (b.id === updated.id ? updated : b)));
      showToast(`Đã chuyển lịch sang "${BOOKING_STATUS[updated.status].label}"`);
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSavingId(undefined);
    }
  };

  return (
    <div className="space-y-6 h-full flex flex-col">
      <PageHeader
        title="Quản lý Lịch trình"
        description="Theo dõi lịch chụp, thử váy, và các cuộc hẹn khách hàng."
        actions={
          <>
            <div className="bg-slate-100 p-1 rounded-lg flex text-sm font-medium">
              {VIEWS.map((v) => (
                <button
                  key={v.id}
                  onClick={() => setView(v.id)}
                  className={cn('px-3 py-1.5 rounded-md transition-colors', view === v.id ? 'bg-white shadow-sm text-slate-900' : 'text-slate-500')}
                >
                  {v.label}
                </button>
              ))}
            </div>
            {canCreate && (
              <Button onClick={() => setCreateOpen(true)}>
                <Plus size={18} className="mr-2" /> Thêm Lịch Mới
              </Button>
            )}
          </>
        }
      />

      {!can('BOOKING_VIEW_ALL') && !user?.staffId && (
        <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          Tài khoản của bạn chưa gắn hồ sơ nhân sự, hãy báo Quản lý gắn giúp rồi tải lại trang để thấy lịch được phân công.
        </div>
      )}

      {!schedule.error && (month.error || contracts.error) && (
        <div role="alert" className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          Chưa tải được {contracts.error ? 'ngày cưới của các hợp đồng' : 'các ngày có lịch trong tháng'}, lịch có thể thiếu dấu.{' '}
          <button onClick={reload} className="font-medium underline">
            Thử lại
          </button>
        </div>
      )}

      <div className="flex flex-col lg:flex-row gap-6 flex-1">
        <MonthCalendar selectedDate={selectedDate} bookedDates={bookedDates} weddingDates={weddingDates} onSelect={setSelectedDate} />
        <ScheduleList
          view={view}
          selectedDate={selectedDate}
          bookings={schedule.data ?? []}
          weddings={weddings.filter((c) => isWithin(c.eventDate!, range))}
          onOpenContract={setOpenContractId}
          onOpenItems={setItemsOf}
          loading={schedule.loading}
          error={schedule.error}
          onRetry={reload}
          onCreate={canCreate ? () => setCreateOpen(true) : undefined}
          onStatusChange={changeStatus}
          onReject={setRejecting}
          savingId={savingId}
          canApprove={can('BOOKING_APPROVE')}
          userId={user?.id}
          staffId={user?.staffId}
        />
      </div>

      {isCreateOpen && <CreateBookingModal defaultDate={selectedDate} onClose={() => setCreateOpen(false)} onCreated={reload} />}
      {openContractId && <ContractDetailPanel contractId={openContractId} onClose={() => setOpenContractId(undefined)} onChanged={reload} />}
      {itemsOf && (
        <Modal isOpen onClose={() => setItemsOf(undefined)} title={`${itemsOf.clientName} · ${itemsOf.type}`} width="max-w-lg">
          <ReservationsSection link={{ bookingId: itemsOf.id }} day={itemsOf.date} canAdd={itemsOf.status !== 'CANCELLED' && itemsOf.status !== 'COMPLETED'} />
        </Modal>
      )}
      {rejecting && <RejectBookingModal booking={rejecting} onClose={() => setRejecting(undefined)} onDone={reload} />}
    </div>
  );
}
