import { useState } from 'react';
import { CalendarPlus, Wrench } from 'lucide-react';
import { assetsApi } from '@/api/assets.api';
import { errorMessage } from '@/api/http';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { useAsync } from '@/hooks/useAsync';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { SlideOver } from '@/components/ui/Modal';
import { EmptyState, ErrorState, Spinner } from '@/components/ui/States';
import { ASSET_CATEGORY, ASSET_STATUS } from '@/constants/labels';
import { daysUntil, todayISO } from '@/lib/date';
import type { Asset, Reservation } from '@/types';
import { ReservationRows } from './ReservationRows';
import { ReserveModal } from './ReserveModal';

interface Props {
  asset: Asset;
  onClose: () => void;
  /** The item's status or schedule changed */
  onChanged: () => void;
  onOpenContract: (id: string) => void;
}

/** One item: its "Lịch sử dụng" and what can be done with it (CR-27) */
export function AssetDetailPanel({ asset, onClose, onChanged, onOpenContract }: Props) {
  const { can } = useAuth();
  const showToast = useToast();
  const schedule = useAsync(() => assetsApi.ofAsset(asset.id), [asset.id]);
  const [reserving, setReserving] = useState(false);
  const [saving, setSaving] = useState(false);
  const changed = () => {
    schedule.reload();
    onChanged();
  };

  const toggleRepair = async () => {
    setSaving(true);
    try {
      await assetsApi.setStatus(asset.id, asset.outOfService ? 'AVAILABLE' : 'MAINTENANCE');
      showToast(asset.outOfService ? 'Món đã cho thuê lại được' : 'Đã chuyển món sang ngưng dùng');
      onChanged();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <SlideOver isOpen onClose={onClose} title={`${asset.code} · ${asset.name}`} width="max-w-lg">
        <div className="space-y-5 text-sm">
          <div className="flex items-start justify-between gap-3">
            <p className="text-slate-600">
              {ASSET_CATEGORY[asset.category]} · size {asset.size} · giặt hấp {asset.maintenanceBufferDays} ngày
            </p>
            <Badge variant={ASSET_STATUS[asset.status].variant}>{asset.outOfService ? 'Ngưng dùng' : ASSET_STATUS[asset.status].label}</Badge>
          </div>
          <div className="flex flex-wrap gap-2">
            {can('ASSET_RESERVE') && !asset.outOfService && (
              <Button className="text-sm" onClick={() => setReserving(true)}>
                <CalendarPlus size={16} className="mr-2" /> Giữ lịch
              </Button>
            )}
            {can('ASSET_CREATE') && (
              <Button variant="outline" className="text-sm" loading={saving} onClick={toggleRepair}>
                <Wrench size={16} className="mr-2" /> {asset.outOfService ? 'Đã sửa xong' : 'Đánh dấu hỏng'}
              </Button>
            )}
          </div>

          <h4 className="font-bold text-slate-900">Lịch sử dụng</h4>
          {schedule.loading ? (
            <Spinner />
          ) : schedule.error ? (
            <ErrorState error={schedule.error} onRetry={schedule.reload} />
          ) : !schedule.data?.length ? (
            <EmptyState message="Món này chưa có lịch thuê." />
          ) : (
            <>
              <Timeline items={schedule.data} />
              <ReservationRows items={schedule.data} show="client" onChanged={changed} onOpenContract={onOpenContract} />
            </>
          )}
        </div>
      </SlideOver>
      {reserving && <ReserveModal day={todayISO()} asset={asset} onClose={() => setReserving(false)} onDone={changed} />}
    </>
  );
}

/** Rental days in rose, cleaning days in amber, one row per reservation, oldest at the bottom like the list */
function Timeline({ items }: { items: Reservation[] }) {
  const days = (from: string, to: string) => daysUntil(to) - daysUntil(from);
  const first = items.reduce((min, r) => (r.startDate < min ? r.startDate : min), items[0].startDate);
  const last = items.reduce((max, r) => (r.lockEndDate > max ? r.lockEndDate : max), items[0].lockEndDate);
  const span = days(first, last) + 1;
  const pct = (n: number) => `${(n / span) * 100}%`;
  return (
    <div className="space-y-1.5" aria-hidden>
      {items.map((r) => (
        <div key={r.id} className="relative h-3 rounded bg-slate-100">
          <div className="absolute inset-y-0 bg-rose-400 rounded-l" style={{ left: pct(days(first, r.startDate)), width: pct(days(r.startDate, r.endDate) + 1) }} />
          {r.lockEndDate > r.endDate && (
            <div className="absolute inset-y-0 bg-amber-300 rounded-r" style={{ left: pct(days(first, r.endDate) + 1), width: pct(days(r.endDate, r.lockEndDate)) }} />
          )}
        </div>
      ))}
      <p className="flex gap-4 text-xs text-slate-500">
        <span className="flex items-center gap-1">
          <span className="w-3 h-3 rounded bg-rose-400" /> Ngày thuê
        </span>
        <span className="flex items-center gap-1">
          <span className="w-3 h-3 rounded bg-amber-300" /> Giặt hấp
        </span>
      </p>
    </div>
  );
}
