import { useState } from 'react';
import { Ban, Pencil, Plus, Printer } from 'lucide-react';
import { contractsApi } from '@/api/contracts.api';
import { useAuth } from '@/contexts/AuthContext';
import { useAsync } from '@/hooks/useAsync';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { SlideOver } from '@/components/ui/Modal';
import { EmptyState, ErrorState, Spinner } from '@/components/ui/States';
import { BOOKING_STATUS, CONTRACT_STATUS } from '@/constants/labels';
import { cn } from '@/lib/cn';
import { todayISO } from '@/lib/date';
import { formatDate, formatDateTime, formatLinePrice, formatVND, weddingCountdown } from '@/lib/format';
import type { Contract, ContractDetail } from '@/types';
import { CreateBookingModal } from '@/features/bookings/components/CreateBookingModal';
import { ReservationsSection } from '@/features/assets/components/ReservationsSection';
import { CancelContractModal } from './CancelContractModal';
import { ContractExportModal } from './ContractExportModal';
import { ContractFormModal } from './ContractFormModal';
import { ContractPaymentModal } from './ContractPaymentModal';

const TABS = { info: 'Thông tin', schedule: 'Lịch trình', payments: 'Thanh toán', history: 'Lịch sử' };
type Tab = keyof typeof TABS;
type Dialog = 'edit' | 'book' | 'pay' | 'cancel' | 'export';

interface Props {
  contractId: string;
  onClose: () => void;
  /** The contract changed, or got a new session */
  onChanged: (contract: Contract) => void;
}

/** Detail of one contract (FN-ADM-CONTR-02, CR-21) */
export function ContractDetailPanel({ contractId, onClose, onChanged }: Props) {
  const { can } = useAuth();
  const { data: detail, error, reload } = useAsync(() => contractsApi.get(contractId), [contractId]);
  const [tab, setTab] = useState<Tab>('info');
  const [dialog, setDialog] = useState<Dialog | null>(null);

  const c = detail?.contract;
  const open = !!c && c.status !== 'COMPLETED' && c.status !== 'CANCELLED';
  // Sending or revoking the link changes what the info tab says
  const closeDialog = () => {
    setDialog(null);
    reload();
  };

  return (
    <>
      <SlideOver isOpen onClose={onClose} title={c ? `Hợp đồng ${c.contractNumber}` : 'Hợp đồng'} width="max-w-lg">
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : !detail || !c ? (
          <Spinner />
        ) : (
          <div className="space-y-5">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="text-lg font-bold text-slate-900">{c.customerName}</p>
                <p className="text-sm text-slate-500">{c.phone}</p>
              </div>
              <Badge variant={CONTRACT_STATUS[c.status].variant}>{CONTRACT_STATUS[c.status].label}</Badge>
            </div>

            <div className="flex flex-wrap gap-2">
              {open && can('CONTRACT_UPDATE') && (
                <Button variant="outline" className="text-sm" onClick={() => setDialog('edit')}>
                  <Pencil size={16} className="mr-2" /> Sửa
                </Button>
              )}
              <Button variant="outline" className="text-sm" onClick={() => setDialog('export')}>
                <Printer size={16} className="mr-2" /> {c.status === 'CANCELLED' ? 'Bản in' : 'Bản in, gửi khách'}
              </Button>
              {open && can('CONTRACT_CANCEL') && (
                <Button variant="ghost" className="text-sm !text-red-600 hover:!bg-red-50" onClick={() => setDialog('cancel')}>
                  <Ban size={16} className="mr-2" /> Hủy hợp đồng
                </Button>
              )}
            </div>

            <div role="tablist" className="bg-slate-100 p-1 rounded-lg grid grid-cols-4 text-sm font-medium">
              {(Object.keys(TABS) as Tab[]).map((id) => (
                <button
                  key={id}
                  role="tab"
                  aria-selected={tab === id}
                  onClick={() => setTab(id)}
                  className={cn('py-2 rounded-md transition-colors', tab === id ? 'bg-white shadow-sm text-slate-900' : 'text-slate-500')}
                >
                  {TABS[id]}
                </button>
              ))}
            </div>

            <div role="tabpanel" aria-label={TABS[tab]}>
              {tab === 'info' && <InfoTab detail={detail} />}
              {tab === 'schedule' && <ScheduleTab detail={detail} open={open} onlyOwn={!can('BOOKING_VIEW_ALL')} onAdd={open && can('BOOKING_CREATE') ? () => setDialog('book') : undefined} />}
              {tab === 'payments' && <PaymentsTab detail={detail} onPay={open && c.remainingAmount > 0 && can('CONTRACT_PAYMENT') ? () => setDialog('pay') : undefined} />}
              {tab === 'history' && <HistoryTab detail={detail} />}
            </div>
          </div>
        )}
      </SlideOver>

      {detail && dialog === 'edit' && <ContractFormModal isOpen editing={detail} onClose={closeDialog} onSaved={onChanged} />}
      {detail && dialog === 'book' && (
        <CreateBookingModal contract={detail.contract} defaultDate={todayISO()} onClose={closeDialog} onCreated={() => onChanged(detail.contract)} />
      )}
      {detail && dialog === 'pay' && <ContractPaymentModal contract={detail.contract} onClose={closeDialog} onSaved={onChanged} />}
      {detail && dialog === 'cancel' && <CancelContractModal detail={detail} onClose={closeDialog} onSaved={onChanged} />}
      {detail && dialog === 'export' && <ContractExportModal contract={detail.contract} onClose={closeDialog} />}
    </>
  );
}

/** What the customer has done with the public link (FN-PUB-CONTR-01) */
function linkState({ acceptedAt, shareExpiresAt }: ContractDetail): string {
  if (acceptedAt) return `Khách đã đồng ý lúc ${formatDateTime(acceptedAt)}`;
  if (!shareExpiresAt) return 'Chưa gửi link, hoặc link đã thu hồi';
  return shareExpiresAt > new Date().toISOString() ? `Đã gửi link, khách chưa đồng ý (hạn ${formatDate(shareExpiresAt)})` : 'Link đã hết hạn, khách chưa đồng ý';
}

function InfoTab({ detail }: { detail: ContractDetail }) {
  const c = detail.contract;
  const rows: Array<[string, string]> = [
    ['Ngày cưới', c.eventDate ? `${formatDate(c.eventDate)}${c.status === 'CANCELLED' ? '' : ` • ${weddingCountdown(c.eventDate)}`}` : '—'],
    ['Địa chỉ', c.customerAddress ?? '—'],
    ['Người phụ trách', c.assigneeName ?? 'Chưa giao'],
    ['Ngày ký', formatDate(c.contractDate)],
    ['Bàn giao', c.deliveredAt ? formatDateTime(c.deliveredAt) : 'Chưa'],
    ['Link cho khách', linkState(detail)],
    ['Ghi chú', c.notes || '—'],
  ];
  return (
    <div className="space-y-5 text-sm">
      <dl className="space-y-3">
        {rows.map(([label, value]) => (
          <div key={label} className="grid grid-cols-3 gap-3">
            <dt className="text-slate-500">{label}</dt>
            <dd className="col-span-2 text-slate-900 whitespace-pre-wrap break-words">{value}</dd>
          </div>
        ))}
      </dl>
      <ul className="border border-slate-200 rounded-xl divide-y divide-slate-100">
        {c.items.map((item, index) => (
          <li key={index} className="p-4">
            <div className="flex justify-between gap-3 font-medium text-slate-900">
              <span>{item.packageName}</span>
              <span className="whitespace-nowrap">{formatLinePrice(item)}</span>
            </div>
            {item.features.length > 0 && <p className="mt-1 text-xs text-slate-500">{item.features.join(' • ')}</p>}
          </li>
        ))}
        <li className="p-4 flex justify-between font-bold text-slate-900">
          <span>Tổng</span>
          <span>{formatVND(c.totalAmount)}</span>
        </li>
      </ul>
    </div>
  );
}

/** CR-15: the wedding day first, then the contract's sessions by date; CR-27: the items held for it */
function ScheduleTab({ detail, open, onlyOwn, onAdd }: { detail: ContractDetail; open: boolean; onlyOwn: boolean; onAdd?: () => void }) {
  const { contract: c, bookings } = detail;
  return (
    <div className="space-y-5 text-sm">
      <div className="p-4 rounded-xl border border-violet-200 bg-violet-50 flex items-center justify-between gap-3">
        <div>
          <p className="font-bold text-slate-900">Ngày cưới</p>
          <p className="text-violet-700">
            {c.eventDate ? formatDate(c.eventDate) : 'Chưa có ngày'}
            {c.eventDate && c.status !== 'CANCELLED' && ` • ${weddingCountdown(c.eventDate)}`}
          </p>
        </div>
        <span className="px-2.5 py-1 rounded-full text-xs font-medium bg-violet-100 text-violet-700 whitespace-nowrap">Ngày chính</span>
      </div>
      {onAdd && (
        <Button className="w-full" onClick={onAdd}>
          <Plus size={18} className="mr-2" /> Thêm buổi
        </Button>
      )}
      {onlyOwn && <p className="text-xs text-slate-500">Bạn chỉ thấy các buổi được phân công hoặc do bạn tạo.</p>}
      {bookings.length === 0 ? (
        <EmptyState message="Chưa có buổi nào được xếp lịch." />
      ) : (
        <ul className="border border-slate-200 rounded-xl divide-y divide-slate-100">
          {bookings.map((b) => (
            <li key={b.id} className={cn('p-4', b.status === 'CANCELLED' && 'opacity-60')}>
              <div className="flex items-start justify-between gap-3">
                <p className="font-medium text-slate-900">{b.type}</p>
                <Badge variant={BOOKING_STATUS[b.status].variant}>{BOOKING_STATUS[b.status].label}</Badge>
              </div>
              <p className="mt-1 text-slate-700">
                {b.time} ngày {formatDate(b.date)}
                {b.venueAddress && ` • ${b.venueAddress}`}
              </p>
              {b.description && <p className="mt-1 text-slate-700 whitespace-pre-line break-words">{b.description}</p>}
              <p className="mt-1 text-xs text-slate-500">Phụ trách: {b.assignedStaff.map((s) => s.name).join(', ') || 'chưa phân công'}</p>
            </li>
          ))}
        </ul>
      )}
      {/* cancelling the contract frees its items: reload then */}
      <ReservationsSection key={c.status} link={{ contractId: c.id }} day={c.eventDate ?? todayISO()} canAdd={open} />
    </div>
  );
}

function PaymentsTab({ detail, onPay }: { detail: ContractDetail; onPay?: () => void }) {
  const { contract: c, payments } = detail;
  const percent = Math.round((c.paidAmount / c.totalAmount) * 100);
  return (
    <div className="space-y-5 text-sm">
      <div>
        <p className="font-medium text-slate-900">
          Đã trả {formatVND(c.paidAmount)} / {formatVND(c.totalAmount)} ({percent}%)
        </p>
        <div className="mt-2 h-2 rounded-full bg-slate-100 overflow-hidden" role="progressbar" aria-label="Đã trả" aria-valuenow={percent} aria-valuemin={0} aria-valuemax={100}>
          <div className="h-full bg-emerald-500" style={{ width: `${percent}%` }} />
        </div>
        {c.remainingAmount > 0 && <p className="mt-2 font-medium text-rose-600">Còn nợ {formatVND(c.remainingAmount)}</p>}
      </div>
      {onPay && (
        <Button className="w-full" onClick={onPay}>
          <Plus size={18} className="mr-2" /> Ghi thu
        </Button>
      )}
      {payments.length === 0 ? (
        <EmptyState message="Chưa thu khoản nào." />
      ) : (
        <ul className="border border-slate-200 rounded-xl divide-y divide-slate-100">
          {payments.map((p) => (
            <li key={p.code} className="p-4">
              <div className="flex justify-between gap-3">
                <span className="font-medium text-slate-900">{p.description}</span>
                <span className={cn('font-bold whitespace-nowrap', p.type === 'INCOME' ? 'text-emerald-600' : 'text-rose-600')}>
                  {p.type === 'INCOME' ? '+' : '-'}
                  {formatVND(p.amount)}
                </span>
              </div>
              <p className="mt-1 text-xs text-slate-500">
                {formatDate(p.transactionDate)} • {p.code}
                {p.recordedBy && ` • ${p.recordedBy} ghi`}
              </p>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function HistoryTab({ detail }: { detail: ContractDetail }) {
  if (!detail.history.length) return <EmptyState message="Chưa có lịch sử cho hợp đồng này." />;
  return (
    <ol className="space-y-4 border-l-2 border-slate-100 pl-4 text-sm">
      {detail.history.map((e, index) => (
        <li key={index}>
          <p className="text-slate-900 break-words">{e.description}</p>
          <p className="mt-1 text-xs text-slate-500">
            {formatDateTime(e.at)}
            {e.actorName && ` • ${e.actorName}`}
          </p>
        </li>
      ))}
    </ol>
  );
}
