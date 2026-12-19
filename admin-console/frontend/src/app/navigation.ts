import { CalendarDays, HeartHandshake, LayoutDashboard, Package, PieChart, Settings, Shirt, Store, Users, type LucideIcon } from 'lucide-react';
import type { AuthUser, Permission } from '@/types';

export interface NavItem {
  path: string;
  label: string;
  icon: LucideIcon;
  /** Open with any of these; neither this nor adminOnly = everyone */
  anyOf?: Permission[];
  adminOnly?: boolean;
}

// Menu + route access (spec §1.5, CR-22)
export const NAVIGATION: NavItem[] = [
  { path: '/dashboard', label: 'Tổng Quan', icon: LayoutDashboard },
  { path: '/bookings', label: 'Lịch Trình', icon: CalendarDays },
  { path: '/customers', label: 'Khách Hàng (CRM)', icon: HeartHandshake },
  { path: '/packages', label: 'Gói Dịch Vụ', icon: Package, anyOf: ['PACKAGE_CREATE', 'PACKAGE_UPDATE', 'PACKAGE_TOGGLE', 'PACKAGE_DELETE'] },
  { path: '/assets', label: 'Kho & Thiết bị', icon: Shirt },
  { path: '/suppliers', label: 'Nhà Cung Cấp', icon: Store },
  { path: '/staff', label: 'Nhân Sự', icon: Users, anyOf: ['STAFF_CREATE', 'TASK_MANAGE'] },
  { path: '/financials', label: 'Kế Toán', icon: PieChart, anyOf: ['FINANCE_VIEW', 'FINANCE_CREATE'] },
  { path: '/settings', label: 'Cài Đặt', icon: Settings, adminOnly: true },
];

export const canOpen = (item: NavItem, user: AuthUser): boolean =>
  item.adminOnly ? user.role === 'ROLE_ADMIN' : !item.anyOf || item.anyOf.some((p) => user.permissions.includes(p));
