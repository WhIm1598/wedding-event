import { useState, type FormEvent } from 'react';
import { bookingsApi } from '@/api/bookings.api';
import { contractsApi } from '@/api/contracts.api';
import { packagesApi } from '@/api/packages.api';
import { staffApi } from '@/api/staff.api';
import { suppliersApi } from '@/api/suppliers.api';
import { useAsync } from '@/hooks/useAsync';
import { useToast } from '@/contexts/ToastContext';
import { useAuth } from '@/contexts/AuthContext';
import { Button } from '@/components/ui/Button';
import { Field, Input, Select, Textarea } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { BOOKING_TYPES, WEDDING_BOOKING } from '@/constants/labels';
import type { Contract } from '@/types';

interface Props {
  defaultDate: string;
  /** Opened from this contract (CR-15): its customer and packages are filled in and it can't be changed */
  contract?: Contract;
  /** Opened from a customer's profile (CR-25): their name and phone are filled in and the booking is linked to them */
  customer?: { id: string; name: string; phone: string };
  onClose: () => void;
  onCreated: () => void;
}

export function CreateBookingModal({ defaultDate, contract, customer, onClose, onCreated }: Props) {
  const showToast = useToast();
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string>();
  const { data: staff = [] } = useAsync(() => staffApi.list());
  // Whoever sees only their own calendar schedules for themselves most of the time, so their own profile starts ticked (CR-26)
  const { user, can } = useAuth();
  const ownStaffId = can('BOOKING_VIEW_ALL') ? null : user?.staffId;
  const { data: packages = [] } = useAsync(() => packagesApi.list());
  // CR-17: places from the supplier book fill the address; the booking keeps only the text
  const { data: suppliers = [] } = useAsync(() => suppliersApi.list());
  const places = suppliers.filter((s) => (s.category === 'VENUE' || s.category === 'RESTAURANT') && s.address);
  const [venue, setVenue] = useState('');
  const { data: contracts = [] } = useAsync(() => (contract ? Promise.resolve([contract]) : contractsApi.list()));
  const openContracts = contracts.filter((c) => c.status !== 'COMPLETED' && c.status !== 'CANCELLED');
  // A booking from a contract takes the contract's customer, phone and package (FN-ADM-CRM-03)
  const [contractId, setContractId] = useState(contract?.id ?? '');
  const [clientName, setClientName] = useState(contract?.customerName ?? customer?.name ?? '');
  const [phone, setPhone] = useState(contract?.phone ?? customer?.phone ?? '');

  const picked = contract ?? contracts.find((c) => c.id === contractId);
  const [type, setType] = useState(BOOKING_TYPES[0]);
  // The contract's wedding day is suggested for its wedding session, until the user picks a date
  const [typedDate, setTypedDate] = useState<string>();
  const eventDate = typedDate ?? ((type === WEDDING_BOOKING && picked?.eventDate) || defaultDate);

  // A contract offers its own packages (CR-14)
  const sold = picked?.items;
  const packageOptions = sold
    ? [...new Map(sold.map((i) => [i.servicePackageId ?? '', i.packageName]))]
    : packages.map((p): [string, string] => [p.id, p.name]);

  const pickContract = (id: string) => {
    setContractId(id);
    const c = contracts.find((x) => x.id === id);
    if (c) {
      setClientName(c.customerName);
      setPhone(c.phone);
    }
  };

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    setSubmitting(true);
    setError(undefined);
    try {
      const created = await bookingsApi.create({
        clientName,
        phone,
        type,
        servicePackageId: String(fd.get('servicePackageId') || '') || undefined,
        eventDate,
        eventTime: String(fd.get('eventTime')),
        venueAddress: String(fd.get('venueAddress') || ''),
        staffIds: fd.getAll('staffIds').map(String),
        contractId: contractId || undefined,
        leadId: contractId ? undefined : customer?.id,
        description: String(fd.get('description') || ''),
      });
      showToast(created.status === 'UPCOMING' ? 'Đã thêm lịch, đang chờ duyệt' : 'Đã thêm lịch trình thành công!');
      onCreated();
      onClose();
    } catch (err) {
      setError((err as Error).message); // e.g. 409 STAFF_SCHEDULE_CONFLICT
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title="Thêm Lịch Trình Mới">
      <form className="space-y-4" onSubmit={handleSubmit}>
        <Field label="Thuộc hợp đồng">
          <Select value={contractId} onChange={(e) => pickContract(e.target.value)}>
            {!contract && <option value="">— Không (lịch tư vấn) —</option>}
            {openContracts.map((c) => (
              <option key={c.id} value={c.id}>
                {c.contractNumber} · {c.customerName}
              </option>
            ))}
          </Select>
        </Field>
        <div className="grid grid-cols-2 gap-4">
          <Field label="Tên khách hàng" required>
            <Input name="clientName" value={clientName} onChange={(e) => setClientName(e.target.value)} placeholder="VD: Lan & Hoàng" required />
          </Field>
          <Field label="Số điện thoại">
            <Input name="phone" type="tel" value={phone} onChange={(e) => setPhone(e.target.value)} pattern="0[35789][0-9]{8}" placeholder="09xxxxxxxx" />
          </Field>
        </div>
        <div className="grid grid-cols-2 gap-4">
          <Field label="Ngày hẹn" required>
            <Input name="eventDate" type="date" value={eventDate} onChange={(e) => setTypedDate(e.target.value)} required />
          </Field>
          <Field label="Giờ hẹn" required>
            <Input name="eventTime" type="time" defaultValue="09:00" required />
          </Field>
        </div>
        <div className="grid grid-cols-2 gap-4">
          <Field label="Loại lịch hẹn">
            <Select name="type" value={type} onChange={(e) => setType(e.target.value)}>
              {BOOKING_TYPES.map((t) => (
                <option key={t}>{t}</option>
              ))}
            </Select>
          </Field>
          <Field label="Gói dịch vụ">
            <Select name="servicePackageId" key={contractId} required={!!sold && packageOptions.length > 1}>
              {sold && packageOptions.length > 1 && <option value="">— Chọn gói —</option>}
              {packageOptions.map(([id, name]) => (
                <option key={id} value={id}>
                  {name}
                </option>
              ))}
            </Select>
          </Field>
        </div>
        <Field label="Địa điểm">
          <div className="space-y-2">
            {places.length > 0 && (
              <Select
                aria-label="Chọn địa điểm từ danh bạ"
                value=""
                onChange={(e) => {
                  const s = places.find((p) => p.id === e.target.value);
                  if (s) setVenue(`${s.name} — ${s.address}`);
                }}
              >
                <option value="">Chọn từ danh bạ nhà cung cấp…</option>
                {places.map((s) => (
                  <option key={s.id} value={s.id}>{s.name} ({s.address})</option>
                ))}
              </Select>
            )}
            <Input name="venueAddress" value={venue} onChange={(e) => setVenue(e.target.value)} maxLength={255} placeholder="VD: Studio Lumière chi nhánh 1" />
          </div>
        </Field>
        <Field label="Mô tả công việc">
          <Textarea name="description" rows={3} maxLength={1000} placeholder="VD: Chụp gia tiên nhà gái, mang thêm đèn flash" />
        </Field>
        <Field label="Nhân viên phụ trách">
          <div className="grid grid-cols-2 gap-2 p-3 border border-slate-200 rounded-lg">
            {staff.map((s) => (
              <label key={s.id} className="flex items-center text-sm text-slate-700">
                <input type="checkbox" name="staffIds" value={s.id} defaultChecked={s.id === ownStaffId} className="mr-2 accent-rose-600" />
                {s.name}
              </label>
            ))}
          </div>
        </Field>
        {error && <p className="text-sm text-red-600 bg-red-50 border border-red-100 rounded-lg p-3">{error}</p>}
        <Button type="submit" className="w-full mt-4" loading={submitting}>
          Lưu Lịch Trình
        </Button>
      </form>
    </Modal>
  );
}
