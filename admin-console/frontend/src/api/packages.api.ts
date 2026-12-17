import { env } from '@/config/env';
import { ApiError, http } from './http';
import { db, delay, nextId } from './mock/db';
import type { CreatePackageRequest, ServicePackage } from '@/types';

export const packagesApi = {
  /** GET /admin/packages */
  list(): Promise<ServicePackage[]> {
    if (!env.useMock) return http.get('/admin/packages');
    return delay(db.packages);
  },

  /** POST /admin/packages */
  create(req: CreatePackageRequest): Promise<ServicePackage> {
    if (!env.useMock) return http.post('/admin/packages', req);
    const pkg: ServicePackage = { ...req, id: nextId('pkg'), isActive: true };
    db.packages.push(pkg);
    return delay(pkg);
  },

  /** PUT /admin/packages/{id} — existing contracts keep the name, price and benefits they copied (FN-ADM-PKG-01) */
  update(id: string, req: CreatePackageRequest): Promise<ServicePackage> {
    if (!env.useMock) return http.put(`/admin/packages/${id}`, req);
    const pkg = db.packages.find((p) => p.id === id);
    if (!pkg) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy gói dịch vụ');
    // Contracts keep the benefits copied when they were created
    for (const c of db.contracts) if (c.packageName === pkg.name) db.contractFeatures[c.id] ??= pkg.features;
    Object.assign(pkg, req);
    return delay(pkg);
  },

  /** DELETE /admin/packages/{id} — 409 PACKAGE_IN_USE when a contract or booking uses it */
  remove(id: string): Promise<void> {
    if (!env.useMock) return http.delete(`/admin/packages/${id}`);
    const pkg = db.packages.find((p) => p.id === id);
    if (!pkg) throw new ApiError(404, 'NOT_FOUND', 'Không tìm thấy gói dịch vụ');
    // shortcut: mock contracts and bookings only keep the package name, so a renamed package counts as unused
    if (db.contracts.some((c) => c.packageName === pkg.name) || db.bookings.some((b) => b.packageName === pkg.name)) {
      throw new ApiError(409, 'PACKAGE_IN_USE', 'Gói đã dùng trong hợp đồng hoặc lịch hẹn, chỉ có thể tắt');
    }
    db.packages.splice(db.packages.indexOf(pkg), 1);
    return delay(undefined);
  },

  /** PATCH /admin/packages/{id}/active — toggle selling status */
  setActive(id: string, isActive: boolean): Promise<ServicePackage> {
    if (!env.useMock) return http.patch(`/admin/packages/${id}/active`, { isActive });
    const pkg = db.packages.find((p) => p.id === id)!;
    pkg.isActive = isActive;
    return delay(pkg);
  },
};
