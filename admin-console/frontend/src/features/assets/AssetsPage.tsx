import { useState, type FormEvent } from 'react';
import { AlertCircle, CalendarDays, Clock, Plus, Upload } from 'lucide-react';
import { assetsApi } from '@/api/assets.api';
import { errorMessage } from '@/api/http';
import { useAsync } from '@/hooks/useAsync';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { Field, Input, Select } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { PageHeader } from '@/components/ui/PageHeader';
import { ErrorState, Spinner } from '@/components/ui/States';
import { ASSET_CATEGORY, ASSET_STATUS } from '@/constants/labels';
import { ContractDetailPanel } from '@/features/contracts/ContractDetailPanel';
import { formatDate } from '@/lib/format';
import type { Asset, AssetCategory, Handover } from '@/types';
import { AssetDetailPanel } from './components/AssetDetailPanel';
import { ReservationRows } from './components/ReservationRows';
import { ImportAssetsModal } from './components/ImportAssetsModal';

const nextBookingLabel = (asset: Asset): string => {
  if (asset.outOfService) return 'Ngưng dùng để sửa';
  if (asset.status === 'IN_USE') return 'Đang cho thuê';
  if (asset.status === 'MAINTENANCE') return 'Đang giặt hấp';
  return asset.nextBookingDate ? formatDate(asset.nextBookingDate) : 'Chưa có lịch';
};

export function AssetsPage() {
  const { can } = useAuth();
  const [category, setCategory] = useState<AssetCategory | ''>('');
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [isImportOpen, setIsImportOpen] = useState(false);
  const { data: assets = [], loading, error, reload } = useAsync(() => assetsApi.list(category || undefined), [category]);
  const { data: conflicts = [], reload: reloadConflicts } = useAsync(() => assetsApi.getConflicts());
  const handover = useAsync(() => assetsApi.handover());
  const [openId, setOpenId] = useState<string>();
  const [openContractId, setOpenContractId] = useState<string>();
  const openAsset = assets.find((a) => a.id === openId);
  const reloadAll = () => {
    reload();
    reloadConflicts();
    handover.reload();
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Kho Đồ & Thiết Bị"
        description="Quản lý Váy Cưới, Vest, và thiết bị chụp ảnh để tránh trùng lịch."
        actions={
          <>
            <Select value={category} onChange={(e) => setCategory(e.target.value as AssetCategory | '')} className="w-auto">
              <option value="">Tất cả danh mục</option>
              {Object.entries(ASSET_CATEGORY).map(([id, label]) => (
                <option key={id} value={id}>
                  {label}
                </option>
              ))}
            </Select>
            {can('ASSET_CREATE') && (
              <Button variant="secondary" onClick={() => setIsImportOpen(true)}>
                <Upload size={18} className="mr-2" /> Nhập từ file
              </Button>
            )}
            {can('ASSET_CREATE') && (
              <Button onClick={() => setIsCreateOpen(true)}>
                <Plus size={18} className="mr-2" /> Thêm Đồ
              </Button>
            )}
          </>
        }
      />

      {conflicts.map((c) => (
        <div key={c.assetCode} className="bg-amber-50 border border-amber-200 rounded-lg p-4 flex items-start gap-3">
          <AlertCircle className="text-amber-600 shrink-0 mt-0.5" size={20} />
          <div>
            <h4 className="text-sm font-bold text-amber-800">Cảnh báo: Trùng lịch trang phục</h4>
            <p className="text-sm text-amber-700 mt-1">{c.message}</p>
          </div>
        </div>
      ))}

      {handover.data && <HandoverBoard handover={handover.data} onChanged={reloadAll} onOpenContract={setOpenContractId} />}

      <Card className="overflow-hidden">
        {loading && <Spinner />}
        {error && <ErrorState error={error} onRetry={reload} />}
        {!loading && !error && (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200">
                  {['Mã / Tên SP', 'Danh mục & Size', 'Trạng thái', 'Lịch tiếp theo & Buffer'].map((h) => (
                    <th key={h} className="py-3 px-6 text-xs font-semibold text-slate-500 uppercase tracking-wider">
                      {h}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {assets.map((asset) => (
                  <tr key={asset.id} className="hover:bg-slate-50/50 transition-colors">
                    <td className="py-4 px-6">
                      <button onClick={() => setOpenId(asset.id)} className="text-left">
                        <span className="block text-sm font-bold text-slate-900 hover:text-rose-600 hover:underline">{asset.name}</span>
                        <span className="block text-xs text-slate-500 font-mono mt-0.5">{asset.code}</span>
                      </button>
                    </td>
                    <td className="py-4 px-6">
                      <div className="text-sm text-slate-700">{ASSET_CATEGORY[asset.category]}</div>
                      <div className="text-xs text-slate-500 mt-0.5">Size: {asset.size}</div>
                    </td>
                    <td className="py-4 px-6">
                      <Badge variant={asset.outOfService ? 'danger' : ASSET_STATUS[asset.status].variant}>{asset.outOfService ? 'Ngưng dùng' : ASSET_STATUS[asset.status].label}</Badge>
                    </td>
                    <td className="py-4 px-6">
                      <div className="text-sm text-slate-700 flex items-center">
                        <CalendarDays size={14} className="mr-2 text-slate-400" />
                        {nextBookingLabel(asset)}
                      </div>
                      {asset.maintenanceBufferDays > 0 && (
                        <div className="text-[10px] text-amber-600 font-medium mt-1 flex items-center">
                          <Clock size={10} className="mr-1" /> Block thêm {asset.maintenanceBufferDays} ngày giặt hấp
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <CreateAssetModal isOpen={isCreateOpen} onClose={() => setIsCreateOpen(false)} onCreated={reload} />
      {isImportOpen && <ImportAssetsModal onClose={() => setIsImportOpen(false)} onImported={reloadAll} />}
      {openAsset && !openContractId && <AssetDetailPanel asset={openAsset} onClose={() => setOpenId(undefined)} onChanged={reloadAll} onOpenContract={setOpenContractId} />}
      {openContractId && <ContractDetailPanel contractId={openContractId} onClose={() => setOpenContractId(undefined)} onChanged={reloadAll} />}
    </div>
  );
}

const HANDOVER: Array<[keyof Handover, string]> = [
  ['overdueReturns', 'Quá hạn trả'],
  ['pending', 'Chờ duyệt'],
  ['toPickup', 'Cần giao hôm nay'],
  ['toReturn', 'Khách trả hôm nay'],
];

/** What needs doing today (FN-ADM-ASSET-04); nothing shown when there is nothing to do */
function HandoverBoard({ handover, onChanged, onOpenContract }: { handover: Handover; onChanged: () => void; onOpenContract: (id: string) => void }) {
  const groups = HANDOVER.filter(([key]) => handover[key].length > 0);
  if (!groups.length) return null;
  return (
    <div className="grid gap-4 md:grid-cols-2">
      {groups.map(([key, label]) => (
        <section key={key} aria-label={label} className="space-y-2">
          <h3 className={`text-sm font-bold ${key === 'overdueReturns' ? 'text-red-600' : 'text-slate-900'}`}>
            {label} ({handover[key].length})
          </h3>
          <ReservationRows items={handover[key]} onChanged={onChanged} onOpenContract={onOpenContract} />
        </section>
      ))}
    </div>
  );
}

function CreateAssetModal({ isOpen, onClose, onCreated }: { isOpen: boolean; onClose: () => void; onCreated: () => void }) {
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    setSubmitting(true);
    try {
      await assetsApi.create({
        code: String(fd.get('code')).trim(),
        name: String(fd.get('name')),
        category: fd.get('category') as AssetCategory,
        size: String(fd.get('size') || 'N/A'),
        maintenanceBufferDays: Number(fd.get('maintenanceBufferDays')) || 0,
      });
      showToast('Đã thêm sản phẩm mới!');
      onCreated();
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal isOpen={isOpen} onClose={onClose} title="Thêm Sản Phẩm Mới">
      <form className="space-y-4" onSubmit={handleSubmit}>
        <Field label="Mã sản phẩm" required>
          <Input name="code" placeholder="Theo cách đặt mã của studio, VD: VAY-005" required maxLength={20} />
        </Field>
        <Field label="Tên sản phẩm" required>
          <Input name="name" required />
        </Field>
        <div className="grid grid-cols-2 gap-4">
          <Field label="Danh mục">
            <Select name="category">
              {Object.entries(ASSET_CATEGORY).map(([id, label]) => (
                <option key={id} value={id}>
                  {label}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Kích cỡ">
            <Input name="size" placeholder="S, M, L..." />
          </Field>
        </div>
        <Field label="Thời gian bảo dưỡng / giặt hấp (Ngày)">
          <Input name="maintenanceBufferDays" type="number" min={0} max={7} defaultValue={1} />
          <p className="text-xs text-slate-400 mt-1">Hệ thống sẽ tự động block những ngày này sau khi khách trả đồ.</p>
        </Field>
        <Button type="submit" className="w-full mt-4" loading={submitting}>
          Lưu Sản Phẩm
        </Button>
      </form>
    </Modal>
  );
}
