import { useState, type FormEvent } from 'react';
import { assetsApi } from '@/api/assets.api';
import { errorMessage } from '@/api/http';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Field, Input, Select, Textarea } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { RESERVATION_STATUS } from '@/constants/labels';
import { todayISO } from '@/lib/date';
import { formatDate, formatDateTime } from '@/lib/format';
import type { Reservation } from '@/types';

interface Props {
  items: Reservation[];
  /** Name the item (lists of a booking or contract) or the customer (list of one item); both when unset */
  show?: 'asset' | 'client';
  onChanged: () => void;
  onOpenContract?: (id: string) => void;
}

/** Reservations with the next step each one allows (FN-ADM-ASSET-03/04, CR-27) */
export function ReservationRows({ items, show, onChanged, onOpenContract }: Props) {
  const { user, can } = useAuth();
  const showToast = useToast();
  const [savingId, setSavingId] = useState<string>();
  const [returning, setReturning] = useState<Reservation>();
  const [rejecting, setRejecting] = useState<Reservation>();

  const run = async (r: Reservation, call: () => Promise<unknown>, done: string) => {
    setSavingId(r.id);
    try {
      await call();
      showToast(done);
      onChanged();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSavingId(undefined);
    }
  };

  const today = todayISO();
  return (
    <>
      <ul className="border border-slate-200 rounded-xl divide-y divide-slate-100 bg-white">
        {items.map((r) => {
          const status = RESERVATION_STATUS[r.status];
          const saving = savingId === r.id;
          const approver = can('ASSET_APPROVE');
          const open = r.status === 'PENDING' || r.status === 'CONFIRMED';
          const late = r.status === 'PICKED_UP' && r.endDate < today;
          return (
            <li key={r.id} className="p-4 text-sm">
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                  {show !== 'client' && (
                    <p className="font-medium text-slate-900">
                      {r.assetName} <span className="font-mono text-xs text-slate-500">{r.assetCode}</span>
                    </p>
                  )}
                  {show !== 'asset' && (
                    <p className={show === 'client' ? 'font-medium text-slate-900' : 'text-slate-700'}>
                      {r.clientName ?? 'Không gắn khách'}
                      {r.contractId && (
                        <>
                          {' • '}
                          {onOpenContract ? (
                            <button onClick={() => onOpenContract(r.contractId!)} className="text-rose-600 font-medium hover:underline">
                              {r.contractNumber}
                            </button>
                          ) : (
                            r.contractNumber
                          )}
                        </>
                      )}
                    </p>
                  )}
                  <p className="mt-1 text-slate-700">
                    {formatDate(r.startDate)} – {formatDate(r.endDate)}
                    {r.lockEndDate > r.endDate && <span className="text-amber-700"> • giặt hấp đến {formatDate(r.lockEndDate)}</span>}
                  </p>
                  {late && <p className="mt-1 font-medium text-red-600">Quá hạn trả từ {formatDate(r.endDate)}</p>}
                  {r.pickedUpAt && (
                    <p className="mt-1 text-xs text-slate-500">
                      Giao lúc {formatDateTime(r.pickedUpAt)}
                      {r.pickedUpByName && ` • ${r.pickedUpByName}`}
                    </p>
                  )}
                  {r.returnNote && <p className="mt-1 text-xs text-slate-500">Khi trả: {r.returnNote}</p>}
                </div>
                <Badge variant={late ? 'danger' : status.variant}>{status.label}</Badge>
              </div>
              <div className="mt-3 flex flex-wrap gap-2 empty:hidden">
                {approver && r.status === 'PENDING' && (
                  <Button className="text-sm" loading={saving} disabled={saving} onClick={() => run(r, () => assetsApi.approve(r.id), 'Đã duyệt giữ lịch')}>
                    Duyệt
                  </Button>
                )}
                {can('ASSET_RESERVE') && r.status === 'CONFIRMED' && r.startDate <= today && (
                  <Button className="text-sm" loading={saving} disabled={saving} onClick={() => run(r, () => assetsApi.pickup(r.id), 'Đã ghi nhận giao đồ')}>
                    Giao đồ
                  </Button>
                )}
                {can('ASSET_RESERVE') && r.status === 'PICKED_UP' && (
                  <Button className="text-sm" disabled={saving} onClick={() => setReturning(r)}>
                    Nhận trả
                  </Button>
                )}
                {open && (approver || r.createdById === user?.id) && (
                  <Button variant="ghost" className="text-sm !text-red-600 hover:!bg-red-50" disabled={saving} onClick={() => setRejecting(r)}>
                    {r.status === 'PENDING' && approver && r.createdById !== user?.id ? 'Từ chối' : 'Hủy giữ lịch'}
                  </Button>
                )}
              </div>
            </li>
          );
        })}
      </ul>
      {returning && <ReturnModal reservation={returning} onClose={() => setReturning(undefined)} onDone={onChanged} />}
      {rejecting && <CancelModal reservation={rejecting} onClose={() => setRejecting(undefined)} onDone={onChanged} />}
    </>
  );
}

function CancelModal({ reservation: r, onClose, onDone }: { reservation: Reservation; onClose: () => void; onDone: () => void }) {
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);
  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await assetsApi.cancel(r.id, String(new FormData(e.currentTarget).get('reason')));
      showToast('Đã hủy giữ lịch, đồ được nhả ra');
      onDone();
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
      setSubmitting(false);
    }
  };
  return (
    <Modal isOpen onClose={onClose} title="Hủy giữ lịch">
      <form className="space-y-4" onSubmit={handleSubmit}>
        <p className="text-sm text-slate-600">
          {r.assetCode} · {r.clientName ?? 'Không gắn khách'} · {formatDate(r.startDate)} – {formatDate(r.endDate)}
        </p>
        <Field label="Lý do (gửi cho người giữ lịch)">
          <Textarea name="reason" aria-label="Lý do" rows={2} maxLength={200} autoFocus />
        </Field>
        <Button type="submit" className="w-full" loading={submitting}>
          Hủy giữ lịch
        </Button>
      </form>
    </Modal>
  );
}

function ReturnModal({ reservation: r, onClose, onDone }: { reservation: Reservation; onClose: () => void; onDone: () => void }) {
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);
  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    setSubmitting(true);
    try {
      const saved = await assetsApi.giveBack(r.id, {
        returnDate: String(fd.get('returnDate')),
        condition: fd.get('condition') === 'NEEDS_REPAIR' ? 'NEEDS_REPAIR' : 'OK',
        note: String(fd.get('note') ?? ''),
      });
      showToast(fd.get('condition') === 'NEEDS_REPAIR' ? 'Đã nhận trả, món chuyển sang ngưng dùng để sửa' : `Đã nhận trả, giặt hấp đến ${formatDate(saved.lockEndDate)}`);
      onDone();
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
      setSubmitting(false);
    }
  };
  return (
    <Modal isOpen onClose={onClose} title={`Nhận trả ${r.assetCode}`}>
      <form className="space-y-4" onSubmit={handleSubmit}>
        <p className="text-sm text-slate-600">
          {r.assetName} · {r.clientName ?? 'Không gắn khách'} · hẹn trả {formatDate(r.endDate)}
        </p>
        <Field label="Ngày trả" required>
          <Input name="returnDate" type="date" defaultValue={todayISO()} min={r.startDate} max={todayISO()} required />
        </Field>
        <Field label="Tình trạng">
          <Select name="condition" defaultValue="OK">
            <option value="OK">Bình thường</option>
            <option value="NEEDS_REPAIR">Hỏng, cần sửa (ngưng cho thuê)</option>
          </Select>
        </Field>
        <Field label="Ghi chú">
          <Textarea name="note" rows={2} maxLength={200} />
        </Field>
        <Button type="submit" className="w-full" loading={submitting}>
          Xác nhận nhận trả
        </Button>
      </form>
    </Modal>
  );
}
