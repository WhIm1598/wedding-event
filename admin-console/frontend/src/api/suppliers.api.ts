import { env } from '@/config/env';
import { ApiError, http } from './http';
import { db, delay, nextId } from './mock/db';
import type { Supplier, SupplierRequest } from '@/types';

/** Mock of the backend's field checks (FN-ADM-SUP-01) */
function checkMock(req: SupplierRequest) {
  const fail = (message: string) => {
    throw new ApiError(400, 'BAD_REQUEST', `Dữ liệu không hợp lệ: ${message}`);
  };
  if (!req.name.trim()) fail('Vui lòng nhập tên');
  if (req.phone && !/^0[35789][0-9]{8}$/.test(req.phone)) fail('Số điện thoại không hợp lệ');
  if (req.rating != null && (req.rating < 1 || req.rating > 5)) fail('Đánh giá từ 1 đến 5');
  if (req.links.some((l) => !/^https?:\/\/.+/.test(l))) fail('Link phải bắt đầu bằng http:// hoặc https://');
  if (req.prices.some((p) => !p.name.trim() || p.price < 0)) fail('Mỗi dòng giá cần tên dịch vụ và giá không âm');
}

const byName = (a: Supplier, b: Supplier) => a.name.localeCompare(b.name, 'vi');

export const suppliersApi = {
  /** GET /admin/suppliers — the whole book, by name; filtering is done on the page */
  list(): Promise<Supplier[]> {
    if (!env.useMock) return http.get('/admin/suppliers');
    return delay([...db.suppliers].sort(byName));
  },

  /** POST /admin/suppliers (SUPPLIER_MANAGE) */
  create(req: SupplierRequest): Promise<Supplier> {
    if (!env.useMock) return http.post('/admin/suppliers', req);
    checkMock(req);
    const supplier: Supplier = { ...req, id: nextId('sup') };
    db.suppliers.push(supplier);
    return delay(supplier);
  },

  /** PUT /admin/suppliers/{id} (SUPPLIER_MANAGE) */
  update(id: string, req: SupplierRequest): Promise<Supplier> {
    if (!env.useMock) return http.put(`/admin/suppliers/${id}`, req);
    const supplier = db.suppliers.find((s) => s.id === id);
    if (!supplier) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy nhà cung cấp');
    checkMock(req);
    Object.assign(supplier, req);
    return delay(supplier);
  },

  /** DELETE /admin/suppliers/{id} (SUPPLIER_MANAGE) — expenses paid to it stay, unlinked */
  remove(id: string): Promise<void> {
    if (!env.useMock) return http.delete(`/admin/suppliers/${id}`);
    const i = db.suppliers.findIndex((s) => s.id === id);
    if (i < 0) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy nhà cung cấp');
    db.suppliers.splice(i, 1);
    db.transactions.filter((t) => t.supplierId === id).forEach((t) => (t.supplierId = null));
    return delay(undefined);
  },
};
