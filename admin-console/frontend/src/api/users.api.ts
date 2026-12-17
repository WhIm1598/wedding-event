import { env } from '@/config/env';
import { ALL_PERMISSIONS, PERMISSION_TEMPLATES } from '@/constants/permissions';
import { ApiError, http } from './http';
import { db, delay, nextId } from './mock/db';
import type { CreatedAccount, CreateUserRequest, PageResponse, Role, UpdateUserRequest, UserAccount } from '@/types';

/** Mock only: the demo admin is the caller */
const MOCK_ACTOR_ID = 'u-admin';

const mockTemporaryPassword = () => `Tam${Math.random().toString(36).slice(2, 7)}${Math.floor(Math.random() * 90 + 10)}`;

/** The linked profile's display fields, as the backend item carries them */
const staffFields = (staffId: string | null) => {
  const s = db.staff.find((x) => x.id === staffId);
  return { staffName: s?.name ?? null, staffCode: s?.code ?? null, staffPosition: s?.position ?? null };
};

function checkStaffLink(staffId: string | null, accountId: string | null) {
  if (staffId && db.users.some((u) => u.staffId === staffId && u.id !== accountId)) {
    throw new ApiError(409, 'STAFF_ALREADY_LINKED', 'Nhân sự này đã có tài khoản đăng nhập');
  }
}

export const usersApi = {
  /** GET /admin/users (FN-ADM-USER-01) */
  list(query: { page?: number; size?: number; role?: Role; active?: boolean } = {}): Promise<PageResponse<UserAccount>> {
    if (!env.useMock) return http.get('/admin/users', query);
    const items = db.users.filter((u) => (!query.role || u.role === query.role) && (query.active === undefined || u.isActive === query.active));
    return delay({ items, page: 0, size: items.length, totalElements: items.length, totalPages: 1 });
  },

  /** POST /admin/users — the temporary password is returned only here */
  create(req: CreateUserRequest): Promise<CreatedAccount> {
    if (!env.useMock) return http.post('/admin/users', req);
    if (db.users.some((u) => u.email.toLowerCase() === req.email.trim().toLowerCase())) {
      throw new ApiError(409, 'EMAIL_EXISTS', 'Email đã được dùng cho một tài khoản khác');
    }
    checkStaffLink(req.staffId, null);
    let staffId = req.staffId;
    // A staff account always has a staff profile (CR-24)
    if (req.role === 'ROLE_STAFF' && !staffId) {
      if (!req.phone) throw new ApiError(400, 'BAD_REQUEST', 'Nhân viên cần số điện thoại để tạo hồ sơ nhân sự');
      const id = nextId('nv');
      db.staff.push({ id, code: id.toUpperCase(), name: req.name, position: 'Nhân viên', phone: req.phone, workStatus: 'WORKING', completedThisMonth: 0, accountEmail: null });
      staffId = id;
    }
    const permissions = req.role === 'ROLE_ADMIN' ? ALL_PERMISSIONS : (req.permissions ?? PERMISSION_TEMPLATES.STAFF.permissions);
    const user: UserAccount = { email: req.email, name: req.name, role: req.role, staffId, ...staffFields(staffId), id: nextId('u'), isActive: true, lastLoginAt: null, permissions };
    db.users.push(user);
    return delay({ user, temporaryPassword: mockTemporaryPassword() });
  },

  /** PATCH /admin/users/{id} — the form sends every field */
  update(id: string, req: UpdateUserRequest): Promise<UserAccount> {
    if (!env.useMock) return http.patch(`/admin/users/${id}`, req);
    const user = db.users.find((u) => u.id === id)!;
    const staysActiveAdmin = req.isActive && req.role === 'ROLE_ADMIN';
    if (id === MOCK_ACTOR_ID && !staysActiveAdmin) {
      throw new ApiError(409, 'CANNOT_MODIFY_SELF', 'Không thể tự khóa hoặc tự hạ quyền tài khoản của mình');
    }
    const otherAdmins = db.users.filter((u) => u.id !== id && u.isActive && u.role === 'ROLE_ADMIN');
    if (user.isActive && user.role === 'ROLE_ADMIN' && !staysActiveAdmin && otherAdmins.length === 0) {
      throw new ApiError(409, 'LAST_ADMIN', 'Phải còn ít nhất một quản lý đang hoạt động');
    }
    // An old account without a profile can still be locked
    if (req.role === 'ROLE_STAFF' && !req.staffId && (req.isActive || user.staffId)) {
      throw new ApiError(400, 'BAD_REQUEST', 'Tài khoản nhân viên phải gắn hồ sơ nhân sự');
    }
    checkStaffLink(req.staffId, id);
    Object.assign(user, req, staffFields(req.staffId), req.role === 'ROLE_ADMIN' && { permissions: ALL_PERMISSIONS });
    return delay(user);
  },

  /** POST /admin/users/{id}/reset-password */
  resetPassword(id: string): Promise<CreatedAccount> {
    if (!env.useMock) return http.post(`/admin/users/${id}/reset-password`);
    return delay({ user: db.users.find((u) => u.id === id)!, temporaryPassword: mockTemporaryPassword() });
  },
};
