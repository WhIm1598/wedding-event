import { useState, type FormEvent } from 'react';
import { bookingsApi } from '@/api/bookings.api';
import { errorMessage } from '@/api/http';
import { useToast } from '@/contexts/ToastContext';
import { Button } from '@/components/ui/Button';
import { Field, Textarea } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { formatDate } from '@/lib/format';
import type { Booking } from '@/types';

/** FN-ADM-CAL-05 */
export function RejectBookingModal({ booking, onClose, onDone }: { booking: Booking; onClose: () => void; onDone: () => void }) {
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const reason = String(new FormData(e.currentTarget).get('reason'));
    setSubmitting(true);
    try {
      await bookingsApi.reject(booking.id, reason);
      showToast('Đã từ chối lịch hẹn');
      onDone();
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
      setSubmitting(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title="Từ chối lịch hẹn">
      <form className="space-y-4" onSubmit={handleSubmit}>
        <p className="text-sm text-slate-600">
          {booking.clientName} · {booking.type} · {booking.time} ngày {formatDate(booking.date)}
        </p>
        <Field label="Lý do (gửi cho người tạo và người được phân công)" required>
          <Textarea name="reason" aria-label="Lý do" rows={3} maxLength={200} required autoFocus />
        </Field>
        <Button type="submit" className="w-full" loading={submitting}>
          Từ chối lịch hẹn
        </Button>
      </form>
    </Modal>
  );
}
