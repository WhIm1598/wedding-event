import type { BadgeVariant } from '@/components/ui/Badge';
import type { ContactChannel, AssetCategory, AssetStatus, ReservationStatus, BookingProgressStatus, BookingStatus, ContractStatus, LeadStage, StaffWorkStatus, StudioRole, StudioStatus, SupplierCategory } from '@/types';

type LabelMap<K extends string> = Record<K, { label: string; variant: BadgeVariant }>;

export const ROLES: LabelMap<StudioRole> = {
  ROLE_ADMIN: { label: 'Quản lý', variant: 'brand' },
  ROLE_STAFF: { label: 'Nhân viên', variant: 'info' },
};

export const STUDIO_STATUS: LabelMap<StudioStatus> = {
  ACTIVE: { label: 'Đang hoạt động', variant: 'success' },
  SUSPENDED: { label: 'Tạm ngưng', variant: 'danger' },
};

export const BOOKING_STATUS: LabelMap<BookingStatus> = {
  UPCOMING: { label: 'Chờ xác nhận', variant: 'warning' },
  IN_PROGRESS: { label: 'Đang thực hiện', variant: 'brand' },
  CONFIRMED: { label: 'Đã xác nhận', variant: 'success' },
  COMPLETED: { label: 'Hoàn thành', variant: 'default' },
  CANCELLED: { label: 'Đã hủy', variant: 'danger' },
};

/** Next execution steps per status (spec §1.6, FN-ADM-CAL-04) with their button labels */
export const BOOKING_NEXT_STEPS: Record<BookingStatus, Array<{ status: BookingProgressStatus; label: string }>> = {
  UPCOMING: [
    { status: 'CONFIRMED', label: 'Duyệt' },
    { status: 'IN_PROGRESS', label: 'Bắt đầu' },
  ],
  CONFIRMED: [{ status: 'IN_PROGRESS', label: 'Bắt đầu' }],
  IN_PROGRESS: [{ status: 'COMPLETED', label: 'Hoàn thành' }],
  COMPLETED: [],
  CANCELLED: [],
};

export const ASSET_STATUS: LabelMap<AssetStatus> = {
  AVAILABLE: { label: 'Sẵn sàng', variant: 'success' },
  IN_USE: { label: 'Đang thuê', variant: 'brand' },
  MAINTENANCE: { label: 'Bảo trì', variant: 'warning' },
};

export const RESERVATION_STATUS: LabelMap<ReservationStatus> = {
  PENDING: { label: 'Chờ duyệt', variant: 'warning' },
  CONFIRMED: { label: 'Đã giữ', variant: 'info' },
  PICKED_UP: { label: 'Đã giao', variant: 'brand' },
  RETURNED: { label: 'Đã trả', variant: 'success' },
  CANCELLED: { label: 'Đã hủy', variant: 'danger' },
};

export const ASSET_CATEGORY: Record<AssetCategory, string> = {
  DRESS: 'Váy Cưới',
  SUIT: 'Vest',
  CAMERA_EQUIPMENT: 'Thiết bị',
};

export const CONTRACT_STATUS: LabelMap<ContractStatus> = {
  DRAFT: { label: 'Nháp', variant: 'default' },
  DEPOSITED: { label: 'Mới cọc', variant: 'warning' },
  IN_PROGRESS: { label: 'Đang thực hiện', variant: 'brand' },
  COMPLETED: { label: 'Đã hoàn thành', variant: 'success' },
  CANCELLED: { label: 'Đã hủy', variant: 'danger' },
};

export const STAFF_STATUS: LabelMap<StaffWorkStatus> = {
  WORKING: { label: 'Đang làm việc', variant: 'success' },
  ON_LEAVE: { label: 'Nghỉ phép', variant: 'warning' },
};

/** Kanban columns in pipeline order (FN-ADM-CRM-01) */
export const LEAD_STAGES: Array<{ id: LeadStage; label: string }> = [
  { id: 'NEW_LEAD', label: 'Mới hỏi' },
  { id: 'IN_CONSULTATION', label: 'Đang tư vấn' },
  { id: 'AWAITING_DEPOSIT', label: 'Chờ cọc' },
  { id: 'IN_PROGRESS', label: 'Đang thực hiện' },
  { id: 'COMPLETED', label: 'Đã hoàn thành' },
];
/** How a customer was contacted (FN-ADM-CRM-02) */
export const CONTACT_CHANNELS: Array<{ id: ContactChannel; label: string }> = [
  { id: 'CALL', label: 'Gọi điện' },
  { id: 'ZALO', label: 'Zalo' },
  { id: 'MEETING', label: 'Gặp trực tiếp' },
  { id: 'NOTE', label: 'Ghi chú' },
];
/** Shown on the board only when asked for (§1.6) */
export const LOST_STAGE: (typeof LEAD_STAGES)[number] = { id: 'LOST', label: 'Đã mất' };

export const WEDDING_BOOKING = 'Ngày Cưới';
export const BOOKING_TYPES = ['Chụp Pre-wedding', 'Chụp Phóng sự cưới', 'Thử Váy / Vest', 'Lễ Ăn Hỏi', WEDDING_BOOKING, 'Tư vấn hợp đồng'];
/** CR-17: kinds of supplier, in filter order */
export const SUPPLIER_CATEGORIES: Array<{ id: SupplierCategory; label: string }> = [
  { id: 'VENUE', label: 'Địa điểm chụp' },
  { id: 'RESTAURANT', label: 'Nhà hàng / Tiệc' },
  { id: 'MEDIA', label: 'Chụp ảnh / Quay phim' },
  { id: 'MAKEUP', label: 'Makeup' },
  { id: 'DECOR', label: 'Hoa / Trang trí' },
  { id: 'OTHER', label: 'Khác' },
];
export const supplierCategoryLabel = (id: SupplierCategory) => SUPPLIER_CATEGORIES.find((c) => c.id === id)?.label ?? id;
export const PACKAGE_TYPES = ['Trọn gói', 'Pre-wedding', 'Ngày Cưới / Lễ', 'Lễ Ăn Hỏi'];
export const STAFF_POSITIONS = ['Thợ Chụp Chính', 'Thợ Phụ / Ánh Sáng', 'Thợ Quay Phim', 'Chuyên Viên Trang Điểm', 'Tư Vấn Viên'];
/** The backend books contract money under these two */
export const CONTRACT_INCOME_CATEGORY = 'Doanh thu HĐ';
export const REFUND_CATEGORY = 'Hoàn tiền HĐ';
export const INCOME_CATEGORIES = [CONTRACT_INCOME_CATEGORY, 'Thu cho thuê trang phục', 'Thu khác'];
export const EXPENSE_CATEGORIES = ['Chi phí in ấn', 'Chi phí vận hành', 'Giặt ủi trang phục', 'Tiền công cộng tác viên', 'Chi khác'];
