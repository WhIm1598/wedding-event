import { useMemo, useState, type FormEvent } from 'react';
import { ExternalLink, MapPin, Phone, Plus, Search, Star, Trash2 } from 'lucide-react';
import { errorMessage } from '@/api/http';
import { suppliersApi } from '@/api/suppliers.api';
import { useAsync } from '@/hooks/useAsync';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { Field, Input, Select, Textarea } from '@/components/ui/Form';
import { Modal } from '@/components/ui/Modal';
import { PageHeader } from '@/components/ui/PageHeader';
import { EmptyState, ErrorState, Spinner } from '@/components/ui/States';
import { SUPPLIER_CATEGORIES, supplierCategoryLabel } from '@/constants/labels';
import { formatVND, parseMoney } from '@/lib/format';
import { cn } from '@/lib/cn';
import type { Supplier, SupplierCategory, SupplierPrice } from '@/types';

/** CR-17 (FN-ADM-SUP-01): the studio's own supplier book; everyone reads it, SUPPLIER_MANAGE changes it */
export function SuppliersPage() {
  const { can } = useAuth();
  const [category, setCategory] = useState<SupplierCategory | ''>('');
  const [query, setQuery] = useState('');
  const [open, setOpen] = useState<Supplier | 'new' | null>(null);
  const { data: suppliers = [], loading, error, reload } = useAsync(() => suppliersApi.list());

  const shown = useMemo(() => {
    const q = query.trim().toLowerCase();
    return suppliers.filter(
      (s) => (!category || s.category === category) && (!q || s.name.toLowerCase().includes(q) || (s.address ?? '').toLowerCase().includes(q)),
    );
  }, [suppliers, category, query]);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Nhà cung cấp"
        description="Địa điểm, nhà hàng, đối tác chụp, makeup, hoa… mà studio hay làm cùng, kèm bảng giá."
        actions={
          can('SUPPLIER_MANAGE') && (
            <Button onClick={() => setOpen('new')}>
              <Plus size={18} className="mr-2" /> Thêm nhà cung cấp
            </Button>
          )
        }
      />

      <div className="flex flex-col md:flex-row gap-3 md:items-center">
        <div className="relative md:w-72">
          <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
          <Input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Tìm theo tên hoặc khu vực" aria-label="Tìm nhà cung cấp" className="pl-9" />
        </div>
        <div className="flex flex-wrap gap-2" role="group" aria-label="Lọc theo loại">
          {[{ id: '' as const, label: 'Tất cả' }, ...SUPPLIER_CATEGORIES].map((c) => (
            <button
              key={c.id}
              type="button"
              aria-pressed={category === c.id}
              onClick={() => setCategory(c.id)}
              className={cn(
                'px-3 py-1.5 rounded-full text-sm border transition-colors',
                category === c.id ? 'bg-rose-600 border-rose-600 text-white' : 'bg-white border-slate-200 text-slate-600 hover:border-rose-300',
              )}
            >
              {c.label}
            </button>
          ))}
        </div>
      </div>

      {loading && !suppliers.length && <Spinner />}
      {error && <ErrorState error={error} onRetry={reload} />}
      {!loading && !error && !shown.length && (
        <EmptyState message={suppliers.length ? 'Không có nhà cung cấp phù hợp' : 'Chưa có nhà cung cấp nào'} />
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {shown.map((s) => (
          <Card key={s.id} onClick={() => setOpen(s)} className="p-5 flex flex-col gap-3 cursor-pointer hover:border-rose-300 transition-colors">
            <div className="flex items-start justify-between gap-2">
              <div className="min-w-0">
                {/* The button makes the card reachable by keyboard; its click bubbles to the card */}
                <button type="button" className="text-left font-bold text-slate-900 hover:text-rose-700 leading-tight">
                  {s.name}
                </button>
                <div className="mt-1 flex flex-wrap items-center gap-2">
                  <Badge variant="brand">{supplierCategoryLabel(s.category)}</Badge>
                  {s.rating && <Rating value={s.rating} />}
                </div>
              </div>
            </div>
            <div className="space-y-1 text-sm text-slate-600">
              {s.address && (
                <p className="flex items-center gap-1.5"><MapPin size={14} className="shrink-0 text-slate-400" /> {s.address}</p>
              )}
              {(s.contactName || s.phone) && (
                <p className="flex items-center gap-1.5">
                  <Phone size={14} className="shrink-0 text-slate-400" />
                  {[s.contactName, s.phone].filter(Boolean).join(' · ')}
                  {s.hasZalo && <span className="text-xs text-sky-600 font-medium">Zalo</span>}
                </p>
              )}
            </div>
            {s.prices.length > 0 && (
              <ul className="border-t border-slate-100 pt-3 space-y-1 text-sm">
                {s.prices.slice(0, 3).map((p, i) => (
                  <li key={i} className="flex justify-between gap-3">
                    <span className="text-slate-600 truncate">{p.name}</span>
                    <span className="font-medium text-slate-900 whitespace-nowrap">{formatVND(p.price)}{p.unit}</span>
                  </li>
                ))}
                {s.prices.length > 3 && <li className="text-xs text-slate-400">+{s.prices.length - 3} dòng giá khác</li>}
              </ul>
            )}
          </Card>
        ))}
      </div>

      {open && <SupplierFormModal key={open === 'new' ? 'new' : open.id} supplier={open === 'new' ? null : open} onClose={() => setOpen(null)} onSaved={reload} />}
    </div>
  );
}

function Rating({ value }: { value: number }) {
  return (
    <span className="flex items-center gap-0.5 text-amber-500" aria-label={`Đánh giá ${value}/5`}>
      {Array.from({ length: value }, (_, i) => <Star key={i} size={12} fill="currentColor" />)}
    </span>
  );
}

const blankPrice = (): SupplierPrice => ({ name: '', price: 0, unit: '' });

function SupplierFormModal({ supplier, onClose, onSaved }: { supplier: Supplier | null; onClose: () => void; onSaved: () => void }) {
  const showToast = useToast();
  const { can } = useAuth();
  const canSave = can('SUPPLIER_MANAGE');
  const [submitting, setSubmitting] = useState(false);
  const [prices, setPrices] = useState<SupplierPrice[]>(supplier?.prices.length ? supplier.prices : canSave ? [blankPrice()] : []);
  const setPrice = (i: number, patch: Partial<SupplierPrice>) => setPrices((rows) => rows.map((r, j) => (j === i ? { ...r, ...patch } : r)));

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    const text = (name: string) => String(fd.get(name) ?? '').trim() || null;
    const rating = String(fd.get('rating'));
    setSubmitting(true);
    try {
      const req = {
        name: String(fd.get('name')).trim(),
        category: String(fd.get('category')) as SupplierCategory,
        contactName: text('contactName'),
        phone: text('phone'),
        hasZalo: fd.get('hasZalo') === 'on',
        address: text('address'),
        links: String(fd.get('links')).split('\n').map((l) => l.trim()).filter(Boolean),
        notes: text('notes'),
        rating: rating ? Number(rating) : null,
        // An untouched empty row is not a price
        prices: prices.filter((p) => p.name.trim() || p.price).map((p) => ({ ...p, name: p.name.trim(), unit: p.unit.trim() })),
      };
      if (supplier) await suppliersApi.update(supplier.id, req);
      else await suppliersApi.create(req);
      showToast(supplier ? 'Đã cập nhật nhà cung cấp' : 'Đã thêm nhà cung cấp');
      onSaved();
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const remove = async () => {
    if (!supplier || !window.confirm(`Xóa "${supplier.name}"? Phiếu chi đã ghi vẫn giữ nguyên.`)) return;
    setSubmitting(true);
    try {
      await suppliersApi.remove(supplier.id);
      showToast('Đã xóa nhà cung cấp');
      onSaved();
      onClose();
    } catch (err) {
      showToast(errorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal isOpen onClose={onClose} title={supplier ? (canSave ? 'Sửa nhà cung cấp' : supplier.name) : 'Thêm nhà cung cấp'}>
      <form onSubmit={handleSubmit}>
        <fieldset disabled={!canSave} className="space-y-4">
          <Field label="Tên đơn vị" required>
            <Input name="name" defaultValue={supplier?.name} maxLength={200} required />
          </Field>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Field label="Loại" required>
              <Select name="category" defaultValue={supplier?.category ?? 'VENUE'}>
                {SUPPLIER_CATEGORIES.map((c) => <option key={c.id} value={c.id}>{c.label}</option>)}
              </Select>
            </Field>
            <Field label="Đánh giá nội bộ">
              <Select name="rating" defaultValue={supplier?.rating ?? ''}>
                <option value="">Chưa đánh giá</option>
                {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{'★'.repeat(n)}</option>)}
              </Select>
            </Field>
            <Field label="Người liên hệ">
              <Input name="contactName" defaultValue={supplier?.contactName ?? ''} maxLength={100} />
            </Field>
            <Field label="Số điện thoại">
              <Input name="phone" type="tel" defaultValue={supplier?.phone ?? ''} pattern="0[35789][0-9]{8}" placeholder="09xxxxxxxx" />
            </Field>
          </div>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input type="checkbox" name="hasZalo" defaultChecked={supplier?.hasZalo} className="accent-rose-600 w-4 h-4" /> Có Zalo
          </label>
          <Field label="Địa chỉ hoặc khu vực">
            <Input name="address" defaultValue={supplier?.address ?? ''} maxLength={255} placeholder="VD: Quận 7, TP.HCM" />
          </Field>
          <Field label="Link Facebook, Google Maps… (mỗi dòng 1 link, tối đa 3)">
            <Textarea name="links" defaultValue={supplier?.links.join('\n')} rows={2} placeholder="https://" />
          </Field>
          {!canSave && supplier && supplier.links.length > 0 && (
            <ul className="space-y-1 text-sm">
              {supplier.links.map((l) => (
                <li key={l}>
                  <a href={l} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 text-rose-700 hover:underline break-all">
                    <ExternalLink size={14} className="shrink-0" /> {l}
                  </a>
                </li>
              ))}
            </ul>
          )}
          <Field label="Ghi chú">
            <Textarea name="notes" defaultValue={supplier?.notes ?? ''} rows={2} maxLength={1000} />
          </Field>

          <div>
            <p className="text-sm font-medium text-slate-700 mb-2">Bảng giá</p>
            {!prices.length && <p className="text-sm text-slate-400">Chưa có bảng giá</p>}
            <div className="space-y-2">
              {prices.map((p, i) => (
                <div key={i} className="grid grid-cols-[1fr_5rem_auto] sm:grid-cols-[1fr_7rem_5rem_auto] gap-2 items-center">
                  <Input className="col-span-3 sm:col-span-1" value={p.name} onChange={(e) => setPrice(i, { name: e.target.value })} placeholder="Dịch vụ" aria-label={`Tên dịch vụ dòng ${i + 1}`} maxLength={200} />
                  <Input
                    // a named row priced 0 (free) shows 0; a new blank row shows the placeholder
                    value={p.price || p.name ? p.price.toLocaleString('vi-VN') : ''}
                    onChange={(e) => setPrice(i, { price: parseMoney(e.target.value) })}
                    inputMode="numeric"
                    placeholder="Giá"
                    aria-label={`Giá dòng ${i + 1}`}
                  />
                  <Input value={p.unit} onChange={(e) => setPrice(i, { unit: e.target.value })} placeholder="/buổi" aria-label={`Đơn vị dòng ${i + 1}`} maxLength={50} />
                  {canSave ? (
                    <button type="button" onClick={() => setPrices((rows) => rows.filter((_, j) => j !== i))} className="p-2 text-slate-400 hover:text-rose-600" aria-label={`Xóa dòng ${i + 1}`}>
                      <Trash2 size={16} />
                    </button>
                  ) : <span />}
                </div>
              ))}
            </div>
            {canSave && prices.length < 50 && (
              <Button type="button" variant="ghost" className="mt-2" onClick={() => setPrices((rows) => [...rows, blankPrice()])}>
                <Plus size={16} className="mr-1" /> Thêm dòng giá
              </Button>
            )}
          </div>

          {canSave && (
            <Button type="submit" className="w-full mt-2" loading={submitting}>
              Lưu nhà cung cấp
            </Button>
          )}
        </fieldset>
        {supplier && canSave && (
          <Button type="button" variant="ghost" className="w-full mt-3 text-rose-600" disabled={submitting} onClick={remove}>
            Xóa nhà cung cấp
          </Button>
        )}
      </form>
    </Modal>
  );
}
