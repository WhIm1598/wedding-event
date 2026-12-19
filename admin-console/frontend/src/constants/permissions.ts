import type { BadgeVariant } from '@/components/ui/Badge';
import type { Permission, UserAccount } from '@/types';
import { ROLES } from './labels';

/** Group and label of each toggle (spec §1.5, CR-22) in screen order; the build fails when a Permission is missing here */
const TOGGLES: Record<Permission, [group: string, label: string]> = {
  DASHBOARD_VIEW: ['Tổng quan', 'Xem doanh thu, biểu đồ'],
  PACKAGE_CREATE: ['Gói dịch vụ', 'Tạo gói'],
  PACKAGE_UPDATE: ['Gói dịch vụ', 'Sửa gói'],
  PACKAGE_TOGGLE: ['Gói dịch vụ', 'Bật/tắt kinh doanh'],
  PACKAGE_DELETE: ['Gói dịch vụ', 'Xóa gói'],
  CONTRACT_CREATE: ['Hợp đồng', 'Tạo hợp đồng'],
  CONTRACT_UPDATE: ['Hợp đồng', 'Sửa hợp đồng (cả gói và tiền)'],
  CONTRACT_PAYMENT: ['Hợp đồng', 'Ghi thu cho hợp đồng'],
  CONTRACT_DELIVER: ['Hợp đồng', 'Xác nhận bàn giao, thu hồi link'],
  CONTRACT_CANCEL: ['Hợp đồng', 'Hủy hợp đồng, hoàn tiền'],
  FINANCE_VIEW: ['Thu chi', 'Xem sổ quỹ, tổng hợp'],
  FINANCE_CREATE: ['Thu chi', 'Ghi phiếu thu, chi'],
  BOOKING_VIEW_ALL: ['Lịch hẹn', 'Xem lịch toàn studio'],
  BOOKING_CREATE: ['Lịch hẹn', 'Tạo lịch hẹn'],
  BOOKING_APPROVE: ['Lịch hẹn', 'Duyệt, từ chối, đổi trạng thái mọi lịch (cần Xem lịch toàn studio)'],
  ASSET_CREATE: ['Kho', 'Thêm món, đánh dấu hỏng/đã sửa'],
  ASSET_RESERVE: ['Kho', 'Giữ lịch đồ, giao và nhận trả'],
  ASSET_APPROVE: ['Kho', 'Duyệt giữ lịch đồ'],
  STAFF_CREATE: ['Nhân sự', 'Thêm hồ sơ'],
  TASK_MANAGE: ['Nhân sự', 'Giao và quản lý công việc'],
  CUSTOMER_MANAGE: ['Khách hàng', 'Tạo, sửa, chuyển giai đoạn, ghi chú liên hệ'],
  CUSTOMER_ASSIGN: ['Khách hàng', 'Giao khách, đổi người phụ trách'],
  SUPPLIER_MANAGE: ['Nhà cung cấp', 'Thêm, sửa, xóa nhà cung cấp'],
};

export const ALL_PERMISSIONS = Object.keys(TOGGLES) as Permission[];

export const PERMISSION_GROUPS = [...new Set(Object.values(TOGGLES).map(([group]) => group))].map((label) => ({
  label,
  items: ALL_PERMISSIONS.filter((id) => TOGGLES[id][0] === label).map((id) => ({ id, label: TOGGLES[id][1] })),
}));

export type TemplateId = 'LEADER' | 'STAFF';

/** Starting points for the toggles, not roles: only the resulting list is saved */
export const PERMISSION_TEMPLATES: Record<TemplateId, { label: string; permissions: Permission[] }> = {
  LEADER: {
    label: 'Leader',
    permissions: [
      'CONTRACT_CREATE', 'CONTRACT_UPDATE', 'CONTRACT_PAYMENT', 'CONTRACT_DELIVER',
      'BOOKING_VIEW_ALL', 'BOOKING_CREATE', 'BOOKING_APPROVE',
      'ASSET_CREATE', 'ASSET_RESERVE', 'ASSET_APPROVE', 'TASK_MANAGE', 'CUSTOMER_MANAGE', 'CUSTOMER_ASSIGN', 'SUPPLIER_MANAGE',
    ],
  },
  /** Same as Permission.STAFF_TEMPLATE in the backend */
  STAFF: { label: 'Nhân viên', permissions: ['BOOKING_CREATE', 'ASSET_RESERVE', 'CUSTOMER_MANAGE'] },
};

export const TEMPLATE_IDS = Object.keys(PERMISSION_TEMPLATES) as TemplateId[];

/** The template with exactly these permissions; undefined = customized */
export const templateOf = (permissions: Permission[]): TemplateId | undefined =>
  TEMPLATE_IDS.find((id) => {
    const template = PERMISSION_TEMPLATES[id].permissions;
    return template.length === permissions.length && template.every((p) => permissions.includes(p));
  });

/** "Quản lý", "Leader", "Nhân viên" or "Tùy chỉnh" for the account list */
export function accessLabel(account: Pick<UserAccount, 'role' | 'permissions'>): { label: string; variant: BadgeVariant } {
  if (account.role === 'ROLE_ADMIN') return ROLES.ROLE_ADMIN;
  const template = templateOf(account.permissions);
  return template ? { label: PERMISSION_TEMPLATES[template].label, variant: 'info' } : { label: 'Tùy chỉnh', variant: 'warning' };
}
