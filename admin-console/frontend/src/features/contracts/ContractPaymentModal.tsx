import { useState, type FormEvent } from 'react';
import { contractsApi } from '@/api/contracts.api';
import { errorMessage } from '@/api/http';
import { useToast } from '@/contexts/ToastContext';
import { Button } from '@/components/ui/Button';
import { Field, Input } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { todayISO } from '@/lib/date';
import { formatVND, parseMoney } from '@/lib/format';
import type { Contract } from '@/types';

/** "Ghi thu" from the contract (CR-21): needs no access to the cash book */
export function ContractPaymentModal({ contract, onClose, onSaved }: { contract: Contract; onClose: () => void; onSaved: (c: Contract) => void }) {
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);
  const [amount, setAmount] = useState(contract.remainingAmount);

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    setSubmitting(true);
    try {
      onSaved(await contractsApi.pay(contract, { amount, transactionDate: String(fd.get('transactionDate')), description: String(fd.get('description')) }));
      showToast(`Đã ghi thu ${formatVND(amount)}`);
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
      setSubmitting(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title={`Ghi thu ${contract.contractNumber}`}>
      <form className="space-y-4" onSubmit={handleSubmit}>
        <p className="text-sm text-slate-600">
          {contract.customerName} còn nợ <strong>{formatVND(contract.remainingAmount)}</strong>
        </p>
        <div className="grid grid-cols-2 gap-4">
          <Field label="Số tiền" required>
            <Input value={amount.toLocaleString('vi-VN')} onChange={(e) => setAmount(parseMoney(e.target.value))} inputMode="numeric" aria-label="Số tiền" required autoFocus />
          </Field>
          <Field label="Ngày thu" required>
            <Input name="transactionDate" type="date" defaultValue={todayISO()} max={todayISO()} aria-label="Ngày thu" required />
          </Field>
        </div>
        <Field label="Nội dung" required>
          <Input name="description" defaultValue={`Thu tiền hợp đồng ${contract.contractNumber} - ${contract.customerName}`} maxLength={255} aria-label="Nội dung" required />
        </Field>
        <Button type="submit" className="w-full" loading={submitting} disabled={!amount}>
          Lưu khoản thu
        </Button>
      </form>
    </Modal>
  );
}
