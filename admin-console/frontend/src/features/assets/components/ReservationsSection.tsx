import { useState } from 'react';
import { Shirt } from 'lucide-react';
import { assetsApi } from '@/api/assets.api';
import { useAuth } from '@/contexts/AuthContext';
import { useAsync } from '@/hooks/useAsync';
import { Button } from '@/components/ui/Button';
import { EmptyState, ErrorState, Spinner } from '@/components/ui/States';
import { ReservationRows } from './ReservationRows';
import { ReserveModal, type ReserveLink } from './ReserveModal';

interface Props {
  link: ReserveLink;
  /** Day the rental is centred on: the session's or the wedding's */
  day: string;
  /** False on a cancelled booking or contract */
  canAdd: boolean;
}

/** "Trang phục & thiết bị" of a booking or contract (CR-27) */
export function ReservationsSection({ link, day, canAdd }: Props) {
  const { can } = useAuth();
  const list = useAsync(() => assetsApi.of(link), ['bookingId' in link ? link.bookingId : link.contractId]);
  const [picking, setPicking] = useState(false);

  return (
    <section className="space-y-3 text-sm" aria-label="Trang phục & thiết bị">
      <div className="flex items-center justify-between gap-3">
        <h4 className="font-bold text-slate-900">Trang phục & thiết bị</h4>
        {canAdd && can('ASSET_RESERVE') && (
          <Button variant="outline" className="text-sm" onClick={() => setPicking(true)}>
            <Shirt size={16} className="mr-2" /> Chọn đồ
          </Button>
        )}
      </div>
      {list.loading ? (
        <Spinner />
      ) : list.error ? (
        <ErrorState error={list.error} onRetry={list.reload} />
      ) : !list.data?.length ? (
        <EmptyState message="Chưa giữ món nào." />
      ) : (
        <ReservationRows items={list.data} show="asset" onChanged={list.reload} />
      )}
      {picking && <ReserveModal day={day} link={link} onClose={() => setPicking(false)} onDone={list.reload} />}
    </section>
  );
}
