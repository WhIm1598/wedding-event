import { useState, type FormEvent } from 'react';
import { assetsApi } from '@/api/assets.api';
import { contractsApi } from '@/api/contracts.api';
import { crmApi } from '@/api/crm.api';
import { errorMessage } from '@/api/http';
import { useAsync } from '@/hooks/useAsync';
import { useToast } from '@/contexts/ToastContext';
import { Button } from '@/components/ui/Button';
import { Field, Input, Select } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { ErrorState, Spinner } from '@/components/ui/States';
import { ASSET_CATEGORY } from '@/constants/labels';
import { addDays } from '@/lib/date';
import { cn } from '@/lib/cn';
import { formatDate } from '@/lib/format';
import type { Asset, AssetCategory, Reservation } from '@/types';

export type ReserveLink = { bookingId: string } | { contractId: string };

interface Props {
  /** Day of the session or the wedding: the rental runs from the day before to the day after */
  day: string;
  /** Who it is for; without it the form asks for a contract or a customer (Kho page) */
  link?: ReserveLink;
  /** Reserving this item (Kho page); otherwise pick one from the list */
  asset?: Asset;
  onClose: () => void;
  onDone: (r: Reservation) => void;
}

/** Pick an item that is free for the dates and hold it (FN-ADM-ASSET-03, CR-27) */
export function ReserveModal({ day, link, asset, onClose, onDone }: Props) {
  const showToast = useToast();
  const [category, setCategory] = useState<AssetCategory>(asset?.category ?? 'DRESS');
  const [size, setSize] = useState(asset?.size ?? '');
  const [start, setStart] = useState(addDays(day, -1));
  const [end, setEnd] = useState(addDays(day, 1));
  const [chosen, setChosen] = useState(asset?.id ?? '');
  const [conflict, setConflict] = useState<string>();
  const [submitting, setSubmitting] = useState(false);

  const validDates = !!start && !!end && end >= start;
  // Size is filtered here, so typing it doesn't call the API on every key
  const list = useAsync(() => (validDates ? assetsApi.availability(category, start, end) : Promise.resolve([])), [category, start, end]);
  const items = (list.data ?? []).filter((a) => (asset ? a.id === asset.id : !size.trim() || a.size.toLowerCase() === size.trim().toLowerCase()));
  // Contracts and customers only when the reservation isn't for a given booking or contract
  const owners = useAsync(() => (link ? Promise.resolve(null) : Promise.all([contractsApi.list(), crmApi.getPipeline()])), []);

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const owner = link ?? ownerOf(String(new FormData(e.currentTarget).get('owner') ?? ''));
    setSubmitting(true);
    setConflict(undefined);
    try {
      const saved = await assetsApi.reserve({ assetId: chosen, rentalStartDate: start, rentalEndDate: end, ...owner });
      showToast(saved.status === 'PENDING' ? 'Đã giữ lịch, chờ Leader hoặc Quản lý duyệt' : 'Đã giữ lịch');
      onDone(saved);
      onClose();
    } catch (err) {
      // Someone took it meanwhile: say so here and show what is free now
      setConflict(errorMessage(err));
      list.reload();
      setSubmitting(false);
    }
  };

  const chosenItem = items.find((a) => a.id === chosen);
  return (
    <Modal isOpen onClose={onClose} title={asset ? `Giữ lịch ${asset.code}` : 'Chọn trang phục & thiết bị'} width="max-w-lg">
      <form className="space-y-4" onSubmit={handleSubmit}>
        {!asset && (
          <div className="grid grid-cols-2 gap-4">
            <Field label="Loại">
              <Select value={category} onChange={(e) => setCategory(e.target.value as AssetCategory)}>
                {Object.entries(ASSET_CATEGORY).map(([id, label]) => (
                  <option key={id} value={id}>
                    {label}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Size">
              <Input value={size} onChange={(e) => setSize(e.target.value)} placeholder="Tất cả" />
            </Field>
          </div>
        )}
        <div className="grid grid-cols-2 gap-4">
          <Field label="Nhận đồ" required>
            <Input type="date" value={start} onChange={(e) => setStart(e.target.value)} required />
          </Field>
          <Field label="Trả đồ" required>
            <Input type="date" value={end} min={start} onChange={(e) => setEnd(e.target.value)} required />
          </Field>
        </div>

        {!link && (
          <Field label="Cho hợp đồng hoặc khách" required>
            {owners.error ? (
              <ErrorState error={owners.error} onRetry={owners.reload} />
            ) : (
              <Select name="owner" required defaultValue="">
                <option value="" disabled>
                  {owners.loading ? 'Đang tải…' : 'Chọn'}
                </option>
                <optgroup label="Hợp đồng">
                  {owners.data?.[0].filter((c) => c.status !== 'CANCELLED' && c.status !== 'COMPLETED').map((c) => (
                    <option key={c.id} value={`c:${c.id}`}>
                      {c.contractNumber} – {c.customerName}
                    </option>
                  ))}
                </optgroup>
                <optgroup label="Khách thuê lẻ">
                  {owners.data?.[1].map((l) => (
                    <option key={l.id} value={`l:${l.id}`}>
                      {l.name} – {l.phone}
                      {/* held on that contract when it is still running (CR-30) */}
                      {l.contract && ` (${l.contract.contractNumber})`}
                    </option>
                  ))}
                </optgroup>
              </Select>
            )}
          </Field>
        )}

        <div role="radiogroup" aria-label="Đồ" className="space-y-2">
          {!validDates ? (
            <p className="text-sm text-red-600">Ngày trả phải sau hoặc bằng ngày nhận.</p>
          ) : list.loading ? (
            <Spinner />
          ) : list.error ? (
            <ErrorState error={list.error} onRetry={list.reload} />
          ) : items.length === 0 ? (
            <p className="text-sm text-slate-500">Không có món nào {size ? `size ${size} ` : ''}trong loại này.</p>
          ) : (
            items.map((a) => (
              <label
                key={a.id}
                title={a.conflictReason ?? undefined}
                className={cn(
                  'flex items-start gap-3 p-3 rounded-lg border text-sm',
                  a.available ? 'cursor-pointer border-slate-200 hover:bg-slate-50' : 'border-slate-100 opacity-50',
                  chosen === a.id && 'border-rose-400 bg-rose-50',
                )}
              >
                <input type="radio" name="asset" className="mt-1" checked={chosen === a.id} disabled={!a.available} onChange={() => setChosen(a.id)} />
                <span className="flex-1 min-w-0">
                  <span className="block font-medium text-slate-900">
                    {a.name} <span className="font-mono text-xs text-slate-500">{a.code}</span> · size {a.size}
                  </span>
                  {a.available ? (
                    <span className="block text-emerald-700">Trống</span>
                  ) : (
                    <span className="block text-slate-600">
                      {a.busyUntil ? `Bận đến ${formatDate(a.busyUntil)}` : 'Ngưng dùng'} — {a.conflictReason}
                    </span>
                  )}
                </span>
              </label>
            ))
          )}
        </div>

        {conflict && (
          <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
            {conflict}
          </p>
        )}
        <Button type="submit" className="w-full" loading={submitting} disabled={!chosenItem?.available}>
          Giữ lịch
        </Button>
      </form>
    </Modal>
  );
}

const ownerOf = (value: string) => (value.startsWith('c:') ? { contractId: value.slice(2) } : { leadId: value.slice(2) });
