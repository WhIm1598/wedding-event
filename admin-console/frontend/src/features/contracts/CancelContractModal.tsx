import { useState, type FormEvent } from 'react';
import { contractsApi } from '@/api/contracts.api';
import { errorMessage } from '@/api/http';
import { useToast } from '@/contexts/ToastContext';
import { Button } from '@/components/ui/Button';
import { Field, Input, Textarea } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { formatVND, parseMoney } from '@/lib/format';
import type { Contract, ContractDetail } from '@/types';

/** FN-ADM-CONTR-02 "Hủy" (CR-21) */
export function CancelContractModal({ detail, onClose, onSaved }: { detail: ContractDetail; onClose: () => void; onSaved: (c: Contract) => void }) {
  const { contract, version } = detail;
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);
  const [refundAmount, setRefundAmount] = useState(0);

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const reason = String(new FormData(e.currentTarget).get('reason'));
    setSubmitting(true);
    try {
      onSaved(await contractsApi.cancel(contract.id, { version, reason, refundAmount }));
      showToast(`Đã hủy hợp đồng ${contract.contractNumber}`);
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
      setSubmitting(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title={`Hủy hợp đồng ${contract.contractNumber}`}>
      <form className="space-y-4" onSubmit={handleSubmit}>
        <p className="text-sm text-slate-600">
          Các lịch hẹn chưa diễn ra và đồ đang giữ của hợp đồng sẽ bị hủy, link gửi khách ngừng hoạt động. Không khôi phục được hợp đồng đã hủy.
        </p>
        <Field label="Lý do" required>
          <Textarea name="reason" aria-label="Lý do" rows={3} maxLength={200} required autoFocus />
        </Field>
        {contract.paidAmount > 0 && (
          <Field label={`Hoàn lại khách (đã trả ${formatVND(contract.paidAmount)})`} required>
            <Input value={refundAmount.toLocaleString('vi-VN')} onChange={(e) => setRefundAmount(parseMoney(e.target.value))} inputMode="numeric" aria-label="Số tiền hoàn lại khách" required />
            <p className="mt-1 text-xs text-slate-500">Studio giữ lại {formatVND(Math.max(0, contract.paidAmount - refundAmount))}. Tiền hoàn tự ghi vào sổ quỹ.</p>
          </Field>
        )}
        <Button type="submit" className="w-full" loading={submitting} disabled={refundAmount > contract.paidAmount}>
          Hủy hợp đồng
        </Button>
      </form>
    </Modal>
  );
}
