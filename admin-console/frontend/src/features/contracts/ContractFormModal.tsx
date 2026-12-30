import { useEffect, useState, type FormEvent } from 'react';
import { DollarSign, HeartHandshake, Package, Plus, X } from 'lucide-react';
import { contractsApi } from '@/api/contracts.api';
import { errorMessage } from '@/api/http';
import { packagesApi } from '@/api/packages.api';
import { useAsync } from '@/hooks/useAsync';
import { useToast } from '@/contexts/ToastContext';
import { Button } from '@/components/ui/Button';
import { Input, Select, Textarea } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { todayISO } from '@/lib/date';
import { formatLinePrice, formatVND, lineAmount, parseMoney } from '@/lib/format';
import type { Contract, ContractDetail } from '@/types';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  /** Edit this contract instead of creating one (CR-21) */
  editing?: ContractDetail;
  /** A new contract for this customer (CR-25); it links to them by phone */
  customer?: { name: string; phone: string };
  onSaved: (contract: Contract) => void;
}

interface Line {
  servicePackageId: string | null;
  unitPrice: number;
  /** CR-29: whole percent off this line */
  discountPercent: number;
}

const Label = ({ children, required }: { children: string; required?: boolean }) => (
  <label className="block text-xs font-medium text-slate-700 mb-1">
    {children} {required && <span className="text-red-500">*</span>}
  </label>
);

export function ContractFormModal({ isOpen, onClose, editing, customer, onSaved }: Props) {
  const contract = editing?.contract;
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);
  const { data: packages = [], loading: loadingPackages } = useAsync(() => packagesApi.list(), [isOpen]);
  const [lines, setLines] = useState<Line[]>(() => contract?.items.map(({ servicePackageId, unitPrice, discountPercent }) => ({ servicePackageId, unitPrice, discountPercent })) ?? [],
  );
  const total = lines.reduce((sum, l) => sum + lineAmount(l.unitPrice, l.discountPercent), 0);
  // null = not typed yet, so it follows 30% of the total; a typed deposit is never overwritten
  const [typedDeposit, setTypedDeposit] = useState<number | null>(null);
  const deposit = typedDeposit ?? Math.round(total * 0.3);

  // What the customer paid above a lower new total goes back to them
  const refund = contract ? Math.max(0, contract.paidAmount - total) : 0;

  const activePackages = packages.filter((p) => p.isActive);
  // A package the contract already has stays as agreed, even when it was renamed, switched off or never linked
  const options = new Map<string | null, { name: string; price: number }>(activePackages.map((p) => [p.id, p]));
  contract?.items.forEach((i) => options.set(i.servicePackageId, { name: i.packageName, price: i.unitPrice }));

  useEffect(() => {
    if (isOpen) return;
    setTypedDeposit(null);
    setLines([]);
  }, [isOpen]);

  const lineOf = (id: string | null): Line => ({ servicePackageId: id, unitPrice: options.get(id)!.price, discountPercent: 0 });
  // Start with the first package
  useEffect(() => {
    if (isOpen && !lines.length && activePackages[0]) setLines([{ servicePackageId: activePackages[0].id, unitPrice: activePackages[0].price, discountPercent: 0 }]);
  }, [isOpen, activePackages, lines]);

  const setLine = (index: number, line: Line) => setLines(lines.map((l, i) => (i === index ? line : l)));
  const addLine = () => {
    const ids = [...options.keys()];
    setLines([...lines, lineOf(ids.find((id) => id && !lines.some((l) => l.servicePackageId === id)) ?? ids[0])]);
  };

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    if (!contract && deposit > total) {
      showToast('Tiền cọc không được lớn hơn tổng giá trị hợp đồng', 'error');
      return;
    }
    setSubmitting(true);
    try {
      const input = {
        customerName: String(fd.get('customerName')),
        phone: String(fd.get('phone')),
        customerAddress: String(fd.get('customerAddress')),
        eventDate: String(fd.get('eventDate')),
        items: lines,
        notes: String(fd.get('notes') || ''),
      };
      const saved = editing
        ? await contractsApi.update(editing.contract.id, { ...input, version: editing.version, refundAmount: refund })
        : await contractsApi.create({ ...input, depositAmount: deposit });
      onSaved(saved);
      // The link only stops working when something really changed
      const linkDropped = editing?.shareExpiresAt && JSON.stringify(saved) !== JSON.stringify(editing.contract);
      showToast(!editing ? 'Đã tạo hợp đồng thành công!' : linkDropped ? 'Đã cập nhật, link cũ ngừng hoạt động. Nhớ gửi lại link để khách xem và đồng ý bản mới.' : 'Đã cập nhật hợp đồng');
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal isOpen={isOpen} onClose={onClose} title={contract ? `Sửa Hợp Đồng ${contract.contractNumber}` : 'Tạo Hợp Đồng Mới'} width="max-w-xl">
      <form className="space-y-5" onSubmit={handleSubmit}>
        <div className="bg-slate-50 p-4 rounded-xl border border-slate-200 space-y-4">
          <h3 className="font-bold text-slate-900 text-sm flex items-center">
            <HeartHandshake className="mr-2 text-rose-600" size={16} /> Thông tin khách hàng
          </h3>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <Label required>Họ tên cô dâu / chú rể</Label>
              <Input name="customerName" defaultValue={contract?.customerName ?? customer?.name} maxLength={100} className="text-sm" aria-label="Họ tên" required />
            </div>
            <div>
              <Label required>Số Zalo / Điện thoại</Label>
              <Input name="phone" defaultValue={contract?.phone ?? customer?.phone} type="tel" aria-label="Số điện thoại" pattern="0[35789][0-9]{8}" className="text-sm" required />
            </div>
            <div className="col-span-2">
              <Label required>Địa chỉ</Label>
              <Input name="customerAddress" defaultValue={contract?.customerAddress ?? ''} maxLength={255} className="text-sm" aria-label="Địa chỉ" required />
            </div>
            <div className="col-span-2">
              <Label required>Ngày cưới</Label>
              <Input name="eventDate" type="date" defaultValue={contract?.eventDate ?? ''} min={contract ? undefined : todayISO()} className="text-sm" aria-label="Ngày cưới" aria-describedby="event-date-hint" required />
              <p id="event-date-hint" className="mt-1 text-xs text-slate-500">
                Hợp đồng chỉ thuê đồ: nhập ngày sử dụng đồ.
              </p>
            </div>
          </div>
        </div>

        <div className="bg-slate-50 p-4 rounded-xl border border-slate-200 space-y-4">
          <h3 className="font-bold text-slate-900 text-sm flex items-center">
            <Package className="mr-2 text-rose-600" size={16} /> Chi tiết dịch vụ
          </h3>
          <div>
            <Label required>Gói dịch vụ, đơn giá và % giảm</Label>
            <div className="space-y-2">
              {lines.map((line, index) => (
                <div key={index}>
                  <div className="flex flex-wrap sm:flex-nowrap items-center gap-2">
                    <Select
                      value={line.servicePackageId ?? ''}
                      onChange={(e) => setLine(index, { ...lineOf(e.target.value || null), discountPercent: line.discountPercent })}
                      className="text-sm w-full sm:flex-1 min-w-0"
                      aria-label={`Gói dịch vụ ${index + 1}`}
                    >
                      {[...options].map(([id, { name }]) => (
                        <option key={id} value={id ?? ''}>
                          {name}
                        </option>
                      ))}
                    </Select>
                    <Input
                      value={line.unitPrice.toLocaleString('vi-VN')}
                      onChange={(e) => setLine(index, { ...line, unitPrice: parseMoney(e.target.value) })}
                      inputMode="numeric"
                      className="text-sm text-right flex-1 sm:flex-none sm:w-36"
                      aria-label={`Đơn giá gói ${index + 1}`}
                      required
                    />
                    <div className="relative w-20 shrink-0" title="Giảm giá riêng cho gói này">
                      <Input
                        value={line.discountPercent || ''}
                        onChange={(e) => setLine(index, { ...line, discountPercent: Math.min(100, Number(e.target.value.replace(/\D/g, '')) || 0) })}
                        inputMode="numeric"
                        placeholder="0"
                        className="text-sm text-right pr-6"
                        aria-label={`Giảm giá gói ${index + 1} (%)`}
                      />
                      <span className="absolute right-2 top-1/2 -translate-y-1/2 text-xs text-slate-400 pointer-events-none">%</span>
                    </div>
                    {lines.length > 1 && (
                      <button
                        type="button"
                        onClick={() => setLines(lines.filter((_, i) => i !== index))}
                        className="p-2 text-slate-400 hover:text-rose-600 rounded-lg"
                        aria-label={`Bỏ gói ${index + 1}`}
                      >
                        <X size={16} />
                      </button>
                    )}
                  </div>
                  {line.discountPercent > 0 && (
                    <p className="mt-1 text-xs text-slate-500 text-right">Sau giảm: {formatLinePrice(line)}</p>
                  )}
                </div>
              ))}
            </div>
            {lines.length > 0 && lines.length < 20 && (
              <button type="button" onClick={addLine} className="mt-2 text-sm font-medium text-rose-600 hover:text-rose-700 flex items-center">
                <Plus size={16} className="mr-1" /> Thêm gói
              </button>
            )}
            {!loadingPackages && !options.size && (
              <p className="mt-1 text-xs text-rose-600">Chưa có gói dịch vụ đang bán. Hãy tạo gói ở mục Gói dịch vụ trước.</p>
            )}
          </div>
          <div>
            <Label>Ghi chú thêm (dịch vụ phát sinh)</Label>
            <Textarea name="notes" defaultValue={contract?.notes} maxLength={1000} aria-label="Ghi chú" rows={2} className="text-sm" />
          </div>
        </div>

        <div className="bg-rose-50/50 p-4 rounded-xl border border-rose-100 space-y-4">
          <h3 className="font-bold text-rose-900 text-sm flex items-center">
            <DollarSign className="mr-2 text-rose-600" size={16} /> Thanh toán
          </h3>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <p className="block text-xs font-medium text-slate-700 mb-1">Tổng giá trị hợp đồng</p>
              <p className="py-2 text-lg font-bold text-slate-900" aria-live="polite">
                {formatVND(total)}
              </p>
            </div>
            {contract ? (
              <div>
                <p className="block text-xs font-medium text-slate-700 mb-1">Khách đã trả</p>
                <p className="py-2 text-lg font-bold text-emerald-700">{formatVND(contract.paidAmount)}</p>
              </div>
            ) : (
              <div>
                <Label required>Tiền cọc đợt 1 (gợi ý 30%)</Label>
                <Input
                  value={deposit.toLocaleString('vi-VN')}
                  onChange={(e) => setTypedDeposit(parseMoney(e.target.value))}
                  inputMode="numeric"
                  className="text-sm font-bold text-rose-700 border-rose-300"
                  required
                />
              </div>
            )}
          </div>
          {refund > 0 && (
            <label className="flex items-start gap-2 p-3 rounded-lg bg-amber-50 border border-amber-200 text-sm text-amber-900">
              <input type="checkbox" required className="mt-0.5 accent-rose-600" />
              <span>
                Tổng mới thấp hơn số khách đã trả. Xác nhận hoàn lại khách <strong>{formatVND(refund)}</strong>; hệ thống tự ghi phiếu chi "Hoàn tiền HĐ".
              </span>
            </label>
          )}
        </div>

        <Button type="submit" className="w-full py-3 rounded-xl font-bold shadow-md shadow-rose-200" loading={submitting} disabled={!lines.length}>
          {contract ? 'Lưu thay đổi' : 'Lưu & Tạo Hợp Đồng'}
        </Button>
      </form>
    </Modal>
  );
}
