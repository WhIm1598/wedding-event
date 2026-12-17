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
import { formatVND, parseMoney } from '@/lib/format';
import type { ServicePackage } from '@/types';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  onCreated: () => void;
}

const Label = ({ children, required }: { children: string; required?: boolean }) => (
  <label className="block text-xs font-medium text-slate-700 mb-1">
    {children} {required && <span className="text-red-500">*</span>}
  </label>
);

export function CreateContractModal({ isOpen, onClose, onCreated }: Props) {
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);
  const { data: packages = [], loading: loadingPackages } = useAsync(() => packagesApi.list(), [isOpen]);
  const [lines, setLines] = useState<Array<{ servicePackageId: string; unitPrice: number }>>([]);
  const total = lines.reduce((sum, l) => sum + l.unitPrice, 0);
  // null = not typed yet, so it follows 30% of the total; a typed deposit is never overwritten
  const [typedDeposit, setTypedDeposit] = useState<number | null>(null);
  const deposit = typedDeposit ?? Math.round(total * 0.3);

  const activePackages = packages.filter((p) => p.isActive);

  useEffect(() => {
    if (isOpen) return;
    setTypedDeposit(null);
    setLines([]);
  }, [isOpen]);

  const lineOf = (pkg: ServicePackage) => ({ servicePackageId: pkg.id, unitPrice: pkg.price });
  // Start with the first package
  useEffect(() => {
    if (isOpen && !lines.length && activePackages[0]) setLines([lineOf(activePackages[0])]);
  }, [isOpen, activePackages, lines]);

  const setLine = (index: number, line: (typeof lines)[number]) => setLines(lines.map((l, i) => (i === index ? line : l)));
  const addLine = () => {
    const unused = activePackages.find((p) => !lines.some((l) => l.servicePackageId === p.id));
    setLines([...lines, lineOf(unused ?? activePackages[0])]);
  };

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    if (deposit > total) {
      showToast('Tiền cọc không được lớn hơn tổng giá trị hợp đồng', 'error');
      return;
    }
    setSubmitting(true);
    try {
      await contractsApi.create({
        customerName: String(fd.get('customerName')),
        phone: String(fd.get('phone')),
        customerAddress: String(fd.get('customerAddress')),
        eventDate: String(fd.get('eventDate')),
        items: lines,
        depositAmount: deposit,
        notes: String(fd.get('notes') || ''),
      });
      showToast('Đã tạo hợp đồng thành công!');
      onCreated();
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal isOpen={isOpen} onClose={onClose} title="Tạo Hợp Đồng Mới" width="max-w-xl">
      <form className="space-y-5" onSubmit={handleSubmit}>
        <div className="bg-slate-50 p-4 rounded-xl border border-slate-200 space-y-4">
          <h3 className="font-bold text-slate-900 text-sm flex items-center">
            <HeartHandshake className="mr-2 text-rose-600" size={16} /> Thông tin khách hàng
          </h3>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <Label required>Họ tên cô dâu / chú rể</Label>
              <Input name="customerName" className="text-sm" required />
            </div>
            <div>
              <Label required>Số Zalo / Điện thoại</Label>
              <Input name="phone" type="tel" pattern="0[35789][0-9]{8}" className="text-sm" required />
            </div>
            <div className="col-span-2">
              <Label required>Địa chỉ</Label>
              <Input name="customerAddress" maxLength={255} className="text-sm" aria-label="Địa chỉ" required />
            </div>
            <div className="col-span-2">
              <Label required>Ngày cưới</Label>
              <Input name="eventDate" type="date" min={todayISO()} className="text-sm" aria-label="Ngày cưới" aria-describedby="event-date-hint" required />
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
            <Label required>Gói dịch vụ và đơn giá</Label>
            <div className="space-y-2">
              {lines.map((line, index) => (
                <div key={index} className="flex flex-wrap sm:flex-nowrap items-center gap-2">
                  <Select
                    value={line.servicePackageId}
                    onChange={(e) => setLine(index, lineOf(activePackages.find((p) => p.id === e.target.value)!))}
                    className="text-sm w-full sm:flex-1 min-w-0"
                    aria-label={`Gói dịch vụ ${index + 1}`}
                  >
                    {activePackages.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.name}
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
              ))}
            </div>
            {lines.length > 0 && lines.length < 20 && (
              <button type="button" onClick={addLine} className="mt-2 text-sm font-medium text-rose-600 hover:text-rose-700 flex items-center">
                <Plus size={16} className="mr-1" /> Thêm gói
              </button>
            )}
            {!loadingPackages && !activePackages.length && (
              <p className="mt-1 text-xs text-rose-600">Chưa có gói dịch vụ đang bán. Hãy tạo gói ở mục Gói dịch vụ trước.</p>
            )}
          </div>
          <div>
            <Label>Ghi chú thêm (dịch vụ phát sinh)</Label>
            <Textarea name="notes" rows={2} className="text-sm" />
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
          </div>
        </div>

        <Button type="submit" className="w-full py-3 rounded-xl font-bold shadow-md shadow-rose-200" loading={submitting} disabled={!activePackages.length}>
          Lưu & Tạo Hợp Đồng
        </Button>
      </form>
    </Modal>
  );
}
