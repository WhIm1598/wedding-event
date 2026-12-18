import { useState, type FormEvent } from 'react';
import { CalendarPlus, FilePlus2 } from 'lucide-react';
import { crmApi } from '@/api/crm.api';
import { errorMessage } from '@/api/http';
import { staffApi } from '@/api/staff.api';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { useAsync } from '@/hooks/useAsync';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Field, Input, Select, Textarea } from '@/components/ui/Form';
import { SlideOver } from '@/components/ui/Modal';
import { ErrorState, Spinner } from '@/components/ui/States';
import { BOOKING_STATUS, CONTACT_CHANNELS, CONTRACT_STATUS, LEAD_STAGES, LOST_STAGE } from '@/constants/labels';
import { todayISO } from '@/lib/date';
import { formatDate, formatDateTime, formatVND, weddingCountdown } from '@/lib/format';
import type { ContactChannel, ContractRef } from '@/types';
import { CreateBookingModal } from '@/features/bookings/components/CreateBookingModal';

interface Props {
  leadId: string;
  onClose: () => void;
  /** The customer changed: the board reloads */
  onChanged: () => void;
  onOpenContract: (contractId: string) => void;
  onCreateContract: (customer: { name: string; phone: string }) => void;
}

const CHANNEL_LABEL: Record<string, string> = Object.fromEntries([...CONTACT_CHANNELS.map((c) => [c.id, c.label]), ['SYSTEM', 'Hệ thống']]);

export const paidLabel = (c: Pick<ContractRef, 'paidAmount' | 'totalAmount'>) =>
  c.paidAmount >= c.totalAmount ? 'Đã trả đủ' : `Đã trả ${Math.floor((c.paidAmount * 100) / Math.max(c.totalAmount, 1))}%`;

/** The customer's profile (FN-ADM-CRM-02, CR-25): details, who looks after them, contracts, bookings, contact notes */
export function CustomerDetailPanel({ leadId, onClose, onChanged, onOpenContract, onCreateContract }: Props) {
  const { can } = useAuth();
  const showToast = useToast();
  const { data: c, error, reload } = useAsync(() => crmApi.getCustomer(leadId), [leadId]);
  const { data: staff = [] } = useAsync(() => staffApi.list());
  const [saving, setSaving] = useState<'info' | 'assign' | 'note' | null>(null);
  const [booking, setBooking] = useState(false);

  const run = async (what: 'info' | 'assign' | 'note', work: () => Promise<unknown>, done: string, after?: () => void) => {
    setSaving(what);
    try {
      await work();
      showToast(done);
      after?.();
      reload();
      onChanged();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSaving(null);
    }
  };

  const saveInfo = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    run('info', () => crmApi.updateCustomer(leadId, {
      name: String(fd.get('name')),
      phone: String(fd.get('phone')),
      hasZalo: fd.get('hasZalo') === 'on',
      interest: String(fd.get('interest') ?? ''),
    }), 'Đã lưu khách hàng');
  };

  const addNote = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const form = e.currentTarget;
    const fd = new FormData(form);
    run('note', () => crmApi.addActivity(leadId, String(fd.get('channel')) as ContactChannel, String(fd.get('content'))), 'Đã ghi chú', () => form.reset());
  };

  const stage = c && [...LEAD_STAGES, LOST_STAGE].find((s) => s.id === c.stage);
  const editable = can('CUSTOMER_MANAGE');

  return (
    <>
      <SlideOver isOpen onClose={onClose} title={c ? c.name : 'Khách hàng'} width="max-w-lg">
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : !c ? (
          <Spinner />
        ) : (
          <div className="space-y-6">
            <div className="flex flex-wrap items-center gap-2">
              <Badge variant="brand">{stage?.label}</Badge>
              {c.eventDate && (
                <span className="text-sm text-slate-600">
                  Cưới {formatDate(c.eventDate)} · <span className="font-medium text-rose-600">{weddingCountdown(c.eventDate)}</span>
                </span>
              )}
            </div>

            <div className="flex flex-wrap gap-2">
              {can('CONTRACT_CREATE') && (
                <Button variant="outline" onClick={() => onCreateContract({ name: c.name, phone: c.phone })}>
                  <FilePlus2 size={16} className="mr-1.5" /> Tạo hợp đồng
                </Button>
              )}
              {can('BOOKING_CREATE') && (
                <Button variant="outline" onClick={() => setBooking(true)}>
                  <CalendarPlus size={16} className="mr-1.5" /> Đặt lịch
                </Button>
              )}
            </div>

            <section className="space-y-2">
              <h3 className="font-semibold text-slate-900">Người phụ trách</h3>
              {can('CUSTOMER_ASSIGN') ? (
                <Select
                  aria-label="Người phụ trách"
                  value={c.assigneeId ?? ''}
                  disabled={saving === 'assign'}
                  onChange={(e) => run('assign', () => crmApi.assign(leadId, e.target.value || null), 'Đã giao khách')}
                >
                  <option value="">Chưa giao</option>
                  {staff.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.name} — {s.position}
                    </option>
                  ))}
                </Select>
              ) : (
                <p className="text-sm text-slate-700">{c.assigneeName ?? 'Chưa giao'}</p>
              )}
            </section>

            <section className="space-y-2">
              <h3 className="font-semibold text-slate-900">Thông tin</h3>
              <form key={c.name + c.phone + c.interest + c.hasZalo} className="space-y-3" onSubmit={saveInfo}>
                <fieldset disabled={!editable} className="space-y-3">
                  <Field label="Tên khách hàng" required>
                    <Input name="name" defaultValue={c.name} maxLength={100} required />
                  </Field>
                  <Field label="Số điện thoại" required>
                    <Input name="phone" type="tel" defaultValue={c.phone} pattern="0[35789][0-9]{8}" required />
                    <label className="flex items-center mt-2 text-sm text-slate-600">
                      <input name="hasZalo" type="checkbox" className="mr-2 accent-rose-600" defaultChecked={c.hasZalo} />
                      Số này có sử dụng Zalo
                    </label>
                  </Field>
                  <Field label="Nhu cầu">
                    <Input name="interest" defaultValue={c.interest ?? ''} maxLength={200} />
                  </Field>
                </fieldset>
                {editable && (
                  <Button type="submit" variant="outline" loading={saving === 'info'}>
                    Lưu thông tin
                  </Button>
                )}
              </form>
            </section>

            <section className="space-y-2">
              <h3 className="font-semibold text-slate-900">Hợp đồng</h3>
              {c.contracts.length === 0 ? (
                <p className="text-sm text-slate-500">Chưa có hợp đồng.</p>
              ) : (
                <ul className="divide-y divide-slate-100 text-sm">
                  {c.contracts.map((k) => (
                    <li key={k.id} className="py-2 flex items-center justify-between gap-3">
                      <button className="text-left min-w-0" onClick={() => onOpenContract(k.id)}>
                        <span className="font-medium text-rose-600 hover:underline">{k.contractNumber}</span>
                        <span className="block text-slate-500">
                          {formatVND(k.totalAmount)} · {paidLabel(k)}
                          {k.eventDate && ` · cưới ${formatDate(k.eventDate)}`}
                        </span>
                      </button>
                      <Badge variant={CONTRACT_STATUS[k.status].variant}>{CONTRACT_STATUS[k.status].label}</Badge>
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="space-y-2">
              <h3 className="font-semibold text-slate-900">Lịch hẹn</h3>
              {c.bookings.length === 0 ? (
                <p className="text-sm text-slate-500">Chưa có lịch hẹn.</p>
              ) : (
                <ul className="divide-y divide-slate-100 text-sm">
                  {c.bookings.map((b) => (
                    <li key={b.id} className="py-2 flex items-center justify-between gap-3">
                      <span>
                        <span className="font-medium text-slate-900">{b.type}</span>
                        <span className="block text-slate-500">
                          {formatDate(b.date)} · {b.time}
                        </span>
                      </span>
                      <Badge variant={BOOKING_STATUS[b.status].variant}>{BOOKING_STATUS[b.status].label}</Badge>
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="space-y-3">
              <h3 className="font-semibold text-slate-900">Liên hệ & dòng thời gian</h3>
              {editable && (
                <form className="space-y-2" onSubmit={addNote}>
                  <div className="flex gap-2">
                    <Select name="channel" aria-label="Kênh liên hệ" className="w-40">
                      {CONTACT_CHANNELS.map((ch) => (
                        <option key={ch.id} value={ch.id}>
                          {ch.label}
                        </option>
                      ))}
                    </Select>
                    <Button type="submit" loading={saving === 'note'}>
                      Ghi
                    </Button>
                  </div>
                  <Textarea name="content" aria-label="Nội dung" rows={2} maxLength={500} placeholder="VD: Khách hẹn thứ 7 qua xem váy" required />
                </form>
              )}
              <ol className="space-y-3 border-l-2 border-slate-100 pl-4">
                {c.activities.map((a) => (
                  <li key={a.id} className="text-sm">
                    <p className="text-slate-900 break-words">{a.content}</p>
                    <p className="text-xs text-slate-500">
                      {CHANNEL_LABEL[a.channel]} · {formatDateTime(a.createdAt)}
                      {a.actorName && ` · ${a.actorName}`}
                    </p>
                  </li>
                ))}
              </ol>
            </section>
          </div>
        )}
      </SlideOver>
      {booking && c && (
        <CreateBookingModal
          defaultDate={todayISO()}
          customer={{ id: c.id, name: c.name, phone: c.phone }}
          onClose={() => setBooking(false)}
          onCreated={reload}
        />
      )}
    </>
  );
}
