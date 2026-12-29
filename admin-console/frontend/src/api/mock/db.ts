// In-memory mock database seeded from docs/templates/lumi_re_studios_admin_dashboard.tsx.
// Dates are relative to today so the demo always has "today" data. Data resets on page reload.
import { ALL_PERMISSIONS, PERMISSION_TEMPLATES } from '@/constants/permissions';
import { ApiError } from '../http';
import { lineAmount } from '@/lib/format';
import { addDays, todayISO } from '@/lib/date';
import { MAX_LOGO_BYTES } from '@/lib/image';
import type {
  AppNotification,
  Asset,
  Booking,
  Contract,
  ContractEvent,
  ContractItem,
  Lead,
  LeadActivity,
  LeadStage,
  Reservation,
  ServicePackage,
  StaffMember,
  StaffTask,
  StudioSettings,
  Transaction,
  Studio,
  Supplier,
  UserAccount,
  ZaloOaSettings,
} from '@/types';

const today = todayISO();
const minutesAgo = (m: number) => new Date(Date.now() - m * 60000).toISOString();

export const delay = <T>(value: T, ms = 300): Promise<T> =>
  new Promise((resolve) => setTimeout(() => resolve(structuredClone(value)), ms));

let seq = 1000;
export const nextId = (prefix: string): string => `${prefix}-${++seq}`;

/** recordedBy is served by GET /contracts/{id} only */
type MockTransaction = Transaction & { recordedBy?: string | null };

/** Status and next booking are derived from the reservations, like the backend (assets.api.ts) */
export type MockAsset = Omit<Asset, 'status' | 'nextBookingDate'>;

/** A seeded reservation; the display fields are copied in like the backend's joins */
const held = (r: Pick<Reservation, 'id' | 'assetId' | 'startDate' | 'endDate' | 'status'> & Partial<Reservation>): Reservation => {
  const asset = assets.find((a) => a.id === r.assetId)!;
  return {
    assetCode: asset.code, assetName: asset.name, bookingId: null, contractId: null, contractNumber: null, clientName: null,
    lockEndDate: addDays(r.endDate, asset.maintenanceBufferDays), createdById: 'u-admin', pickedUpAt: null, pickedUpByName: null, returnNote: null,
    ...r,
  };
};

/** Without recipientId the whole studio sees it (FN-ADM-NOTI-01) */
type MockNotification = AppNotification & { recipientId?: string };

const staff: StaffMember[] = [
  { id: 'nv-01', code: 'NV-001', name: 'Tuấn Photo', position: 'Thợ Chụp Chính', phone: '0901234567', workStatus: 'WORKING', completedThisMonth: 12, accountEmail: null },
  { id: 'nv-02', code: 'NV-002', name: 'Hương Sale', position: 'Tư Vấn Viên', phone: '0987654321', workStatus: 'WORKING', completedThisMonth: 45, accountEmail: null },
  { id: 'nv-03', code: 'NV-003', name: 'Minh Video', position: 'Thợ Quay Phim', phone: '0912345678', workStatus: 'ON_LEAVE', completedThisMonth: 8, accountEmail: null },
  { id: 'nv-04', code: 'NV-004', name: 'Trang Makeup', position: 'Chuyên Viên Trang Điểm', phone: '0977777777', workStatus: 'WORKING', completedThisMonth: 15, accountEmail: null },
];

const ref = (id: string) => {
  const s = staff.find((x) => x.id === id)!;
  return { id: s.id, name: s.name, role: s.position };
};

const packages: ServicePackage[] = [
  { id: 'pkg-1', name: 'Gói Kim Cương (Ngày Cưới)', price: 25_000_000, type: 'Trọn gói', isActive: true,
    features: ['2 Thợ Phóng sự', '1 Quay Phim', '1 Album Photobook 30x30', 'Makeup & Làm tóc trọn ngày', 'Tặng 2 Ảnh Cổng'] },
  { id: 'pkg-2', name: 'Gói Tiêu Chuẩn (Pre-wedding)', price: 12_500_000, type: 'Pre-wedding', isActive: true,
    features: ['1 Thợ Chụp', '2 Địa điểm nội thành', '2 Váy + 2 Vest', 'Makeup & Làm tóc đi kèm'] },
  { id: 'pkg-3', name: 'Gói Lễ Ăn Hỏi', price: 6_000_000, type: 'Lễ Ăn Hỏi', isActive: true,
    features: ['1 Thợ Chụp truyền thống', 'Giao toàn bộ file gốc', 'Chỉnh sửa 50 file'] },
  // CR-16: the sample project's packages, switched off like deploy/demo-project.py makes them
  { id: 'pkg-s1', name: 'Chụp ảnh cưới Pre-wedding (mẫu)', price: 10_800_000, type: 'Pre-wedding', isActive: false,
    features: ['1 thợ chụp + 1 makeup', '2 địa điểm', '2 váy + 1 vest', 'Album 30x30'] },
  { id: 'pkg-s2', name: 'Phóng sự Lễ ăn hỏi (mẫu)', price: 4_500_000, type: 'Lễ Ăn Hỏi', isActive: false,
    features: ['1 thợ chụp phóng sự', 'Giao toàn bộ file gốc'] },
  { id: 'pkg-s3', name: 'Phóng sự Tiệc cưới hai nhà (mẫu)', price: 7_200_000, type: 'Phóng sự cưới', isActive: false,
    features: ['Tiệc nhà gái và tiệc nhà trai', '1 thợ chụp mỗi tiệc', 'Chỉnh sửa 100 ảnh'] },
  { id: 'pkg-s4', name: 'Makeup cô dâu 3 buổi (mẫu)', price: 8_100_000, type: 'Trang điểm', isActive: false,
    features: ['Lễ ăn hỏi', 'Tiệc nhà gái', 'Tiệc nhà trai'] },
];

/**
 * CR-16: the sample project from docs/templates/wedding-master-plan.md, the same couple deploy/demo-project.py loads,
 * caught halfway: wedding in 40 days, sessions counted back from it as in the template, two of three installments paid.
 */
const wd = (offset: number) => addDays(today, 40 + offset);
const SAMPLE = { name: 'Ngọc Anh & Minh Đức', phone: '0909161616', contractId: 'hd-105', contractNumber: 'HD-105' };

/** A contract line: copies the package's name and benefits like the backend's ContractItem */
export const toContractItem = (pkg: ServicePackage, unitPrice: number, discountPercent = 0): ContractItem => ({
  servicePackageId: pkg.id,
  packageName: pkg.name,
  features: pkg.features,
  unitPrice,
  discountPercent,
  amount: lineAmount(unitPrice, discountPercent),
});

const assets: MockAsset[] = [
  { id: 'as-1', code: 'VAY-001', name: 'Vera Wang đuôi cá đính đá', category: 'DRESS', size: 'M', outOfService: false, maintenanceBufferDays: 3 },
  { id: 'as-2', code: 'VST-002', name: 'Vest đen Hàn Quốc', category: 'SUIT', size: '42R', outOfService: false, maintenanceBufferDays: 1 },
  { id: 'as-3', code: 'VAY-003', name: 'Soiree bồng bềnh công chúa', category: 'DRESS', size: 'S', outOfService: false, maintenanceBufferDays: 3 },
  { id: 'as-4', code: 'MAY-004', name: 'Sony A7IV + Lens 35mm GM', category: 'CAMERA_EQUIPMENT', size: 'N/A', outOfService: false, maintenanceBufferDays: 0 },
];

export const db = {
  staff,

  // Studios of the platform (FN-PLT-01); the demo studio is the first one
  studios: [
    { id: 'st-1', name: 'LUMIÈRE STUDIOS', status: 'ACTIVE', subscriptionExpiresAt: null, usable: true, logo: null, adminCount: 1, createdAt: minutesAgo(60 * 24 * 90) },
    { id: 'st-2', name: 'Studio Hoa Biển', status: 'SUSPENDED', subscriptionExpiresAt: addDays(today, -5), usable: false, logo: null, adminCount: 1, createdAt: minutesAgo(60 * 24 * 30) },
  ] as Studio[],

  // Login accounts (FN-ADM-USER-01); ids match the demo users in auth.api.ts
  users: [
    { id: 'u-admin', email: 'admin@lumiere.vn', name: 'Quản Lý Studio', role: 'ROLE_ADMIN', staffId: null, staffName: null, staffCode: null, staffPosition: null, isActive: true, lastLoginAt: minutesAgo(5), permissions: ALL_PERMISSIONS },
    { id: 'u-staff', email: 'staff@lumiere.vn', name: 'Nhân Viên', role: 'ROLE_STAFF', staffId: 'nv-02', staffName: 'Hương Sale', staffCode: 'NV-002', staffPosition: 'Tư Vấn Viên', isActive: true, lastLoginAt: minutesAgo(180), permissions: PERMISSION_TEMPLATES.STAFF.permissions },
  ] as UserAccount[],

  packages,

  bookings: [
    { id: 'bk-101', date: today, time: '09:00', clientName: 'Lan & Hoàng', phone: '0901112222', type: 'Chụp Pre-wedding', packageName: 'Gói Kim Cương (Ngày Cưới)', status: 'IN_PROGRESS', assignedStaff: [ref('nv-01')], contractId: 'hd-102', contractNumber: 'HD-102' },
    { id: 'bk-106', date: addDays(today, 12), time: '10:00', clientName: 'Nguyễn Thị Lan', phone: '0901112222', type: 'Thử Váy / Vest', packageName: 'Gói Kim Cương (Ngày Cưới)', status: 'UPCOMING', assignedStaff: [ref('nv-02')], contractId: 'hd-102', contractNumber: 'HD-102' },
    { id: 'bk-102', date: today, time: '11:30', clientName: 'Mai & Huy', type: 'Thử Váy / Vest', packageName: 'Gói Kim Cương (Ngày Cưới)', status: 'UPCOMING', assignedStaff: [ref('nv-02')] },
    { id: 'bk-103', date: addDays(today, 1), time: '14:00', clientName: 'Linh & Tuấn', type: 'Lễ Ăn Hỏi', packageName: 'Gói Lễ Ăn Hỏi', status: 'UPCOMING', assignedStaff: [ref('nv-03')] },
    { id: 'bk-104', date: addDays(today, 2), time: '08:00', clientName: 'Trang & Hiếu', type: 'Chụp Pre-wedding', packageName: 'Gói Kim Cương (Ngày Cưới)', status: 'CONFIRMED', assignedStaff: [ref('nv-01'), ref('nv-04')] },
    { id: 'bk-105', date: addDays(today, 9), time: '07:30', clientName: 'Ngọc & Hoàng', type: 'Chụp Phóng sự cưới', packageName: 'Gói Kim Cương (Ngày Cưới)', status: 'CONFIRMED', assignedStaff: [ref('nv-01'), ref('nv-03')] },
    ...([
      ['bk-201', -85, '09:00', 'Thử Váy / Vest', 'Tại studio', 'pkg-s1', 'COMPLETED', ['nv-04']],
      ['bk-202', -80, '06:30', 'Chụp Pre-wedding', 'Hồ Tây và phố cổ Hà Nội', 'pkg-s1', 'COMPLETED', ['nv-01', 'nv-04']],
      ['bk-203', -75, '09:00', 'Lễ Ăn Hỏi', 'Nhà gái — 12 Phan Đình Phùng, Ba Đình, Hà Nội', 'pkg-s2', 'COMPLETED', ['nv-01']],
      ['bk-204', -37, '10:00', 'Chụp Phóng sự cưới', 'Tiệc cưới nhà gái — Trung tâm tiệc cưới Hoa Sen', 'pkg-s3', 'CONFIRMED', ['nv-01']],
      ['bk-205', 0, '10:45', 'Ngày Cưới', 'Tiệc cưới nhà trai — Khách sạn Melia Hà Nội', 'pkg-s3', 'CONFIRMED', ['nv-01', 'nv-04']],
    ] as const).map(([id, offset, time, type, venueAddress, pkg, status, who]): Booking => ({
      id, date: wd(offset), time, clientName: SAMPLE.name, phone: SAMPLE.phone, type, venueAddress, status,
      packageName: packages.find((p) => p.id === pkg)!.name, assignedStaff: who.map(ref), contractId: SAMPLE.contractId, contractNumber: SAMPLE.contractNumber,
    })),
  ] as Booking[],

  assets,

  // Like the backend's demo data: one item out, one being cleaned, a legacy overlap for the warning, one to hand over, one to approve
  reservations: [
    held({ id: 'rs-1', assetId: 'as-2', startDate: addDays(today, -1), endDate: addDays(today, 1), status: 'PICKED_UP', bookingId: 'bk-101', contractId: 'hd-102', contractNumber: 'HD-102', clientName: 'Lan & Hoàng', pickedUpAt: minutesAgo(60 * 24), pickedUpByName: 'Hương Sale' }),
    held({ id: 'rs-2', assetId: 'as-3', startDate: addDays(today, -3), endDate: addDays(today, -1), status: 'RETURNED', contractId: 'hd-103', contractNumber: 'HD-103', clientName: 'Trần Văn Huy' }),
    held({ id: 'rs-3', assetId: 'as-1', startDate: addDays(today, 11), endDate: addDays(today, 12), status: 'CONFIRMED', bookingId: 'bk-106', contractId: 'hd-102', contractNumber: 'HD-102', clientName: 'Nguyễn Thị Lan' }),
    held({ id: 'rs-4', assetId: 'as-1', startDate: addDays(today, 14), endDate: addDays(today, 15), status: 'CONFIRMED', contractId: 'hd-104', contractNumber: 'HD-104', clientName: 'Lê Hoàng C' }),
    held({ id: 'rs-5', assetId: 'as-4', startDate: today, endDate: today, status: 'CONFIRMED', bookingId: 'bk-102', clientName: 'Mai & Huy' }),
    held({ id: 'rs-6', assetId: 'as-4', startDate: addDays(today, 14), endDate: addDays(today, 14), status: 'PENDING', clientName: 'Quốc & Anh', createdById: 'u-staff' }),
    held({ id: 'rs-7', assetId: 'as-1', startDate: wd(-85), endDate: wd(-80), status: 'RETURNED', bookingId: 'bk-202', contractId: SAMPLE.contractId, contractNumber: SAMPLE.contractNumber, clientName: SAMPLE.name }),
    held({ id: 'rs-8', assetId: 'as-3', startDate: wd(-1), endDate: wd(1), status: 'CONFIRMED', contractId: SAMPLE.contractId, contractNumber: SAMPLE.contractNumber, clientName: SAMPLE.name }),
  ] as Reservation[],

  tasks: [
    { id: 't-1', staffId: 'nv-01', title: 'Chuẩn bị trang phục cho khách Lan & Hoàng', dueDate: today, completed: false },
    { id: 't-2', staffId: 'nv-04', title: 'Makeup cô dâu Mai - Lễ Ăn Hỏi', dueDate: addDays(today, -1), completed: true },
    { id: 't-3', staffId: 'nv-01', title: 'Kiểm tra pin và thẻ nhớ máy Sony A7IV', dueDate: today, completed: false },
    { id: 't-4', staffId: 'nv-01', title: 'Chỉnh sửa và gửi khách nghiệm thu ảnh Pre-wedding', dueDate: wd(-59), notes: 'Dự án mẫu HD-105', completed: true },
    { id: 't-5', staffId: 'nv-01', title: 'Chuẩn bị kịch bản chụp phóng sự tiệc nhà gái', dueDate: addDays(today, 1), notes: 'Dự án mẫu HD-105', completed: false },
    { id: 't-6', staffId: 'nv-04', title: 'Chốt giờ makeup cô dâu ngày cưới với nhà trai', dueDate: wd(-7), notes: 'Dự án mẫu HD-105', completed: false },
  ] as StaffTask[],

  contracts: [
    { id: 'hd-102', contractNumber: 'HD-102', customerName: 'Nguyễn Thị Lan', phone: '0901112222', hasZalo: true, items: [toContractItem(packages[0], 25_000_000)], totalAmount: 25_000_000, paidAmount: 10_000_000, remainingAmount: 15_000_000, contractDate: addDays(today, -20), eventDate: addDays(today, 23), customerAddress: '45 Lê Lợi, Q1, TP.HCM', status: 'IN_PROGRESS' },
    { id: 'hd-103', contractNumber: 'HD-103', customerName: 'Trần Văn Huy', phone: '0988889999', hasZalo: true, items: [toContractItem(packages[2], 6_000_000)], totalAmount: 6_000_000, paidAmount: 6_000_000, remainingAmount: 0, contractDate: addDays(today, -45), eventDate: addDays(today, -43), customerAddress: '12 Trần Phú, Q5, TP.HCM', status: 'COMPLETED', deliveredAt: `${addDays(today, -41)}T03:00:00Z` },
    { id: 'hd-104', contractNumber: 'HD-104', customerName: 'Lê Hoàng C', phone: '0911223344', hasZalo: false, items: [toContractItem(packages[1], 12_500_000)], totalAmount: 12_500_000, paidAmount: 2_500_000, remainingAmount: 10_000_000, contractDate: addDays(today, -3), eventDate: addDays(today, 75), customerAddress: '8 Nguyễn Trãi, Q5, TP.HCM', status: 'DEPOSITED' },
    { id: SAMPLE.contractId, contractNumber: SAMPLE.contractNumber, customerName: SAMPLE.name, phone: SAMPLE.phone, hasZalo: true,
      items: packages.filter((p) => p.id.startsWith('pkg-s')).map((p) => toContractItem(p, p.price)), totalAmount: 30_600_000, paidAmount: 24_480_000, remainingAmount: 6_120_000,
      contractDate: wd(-95), eventDate: wd(0), customerAddress: '12 Phan Đình Phùng, Ba Đình, Hà Nội', status: 'IN_PROGRESS',
      notes: 'Dự án mẫu dựng từ Wedding Master Plan (CR-16). Cưới nhà gái trước nhà trai 37 ngày.' },
  ] as Contract[],

  leads: [
    { id: 'ld-1', name: 'Minh & Châu', phone: '0933111222', hasZalo: true, interest: 'Gói Lễ Ăn Hỏi', stage: 'NEW_LEAD', createdAt: today, assigneeId: null },
    { id: 'ld-2', name: 'Quốc & Anh', phone: '0977888999', hasZalo: true, interest: 'Gói Kim Cương', stage: 'IN_CONSULTATION', createdAt: addDays(today, -3), assigneeId: 'nv-02' },
    { id: 'ld-3', name: 'Thảo & Đạt', phone: '0988111333', hasZalo: false, interest: 'Gói Tiêu Chuẩn', stage: 'AWAITING_DEPOSIT', createdAt: addDays(today, -4), assigneeId: 'nv-02' },
    { id: 'ld-4', name: 'Nguyễn Thị Lan', phone: '0901112222', hasZalo: true, interest: 'Gói Kim Cương', stage: 'IN_PROGRESS', createdAt: addDays(today, -25), assigneeId: 'nv-01' },
    { id: 'ld-5', name: 'Trần Văn Huy', phone: '0988889999', hasZalo: true, interest: 'Gói Lễ Ăn Hỏi', stage: 'COMPLETED', createdAt: addDays(today, -50), assigneeId: 'nv-03' },
    { id: 'ld-6', name: SAMPLE.name, phone: SAMPLE.phone, hasZalo: true, interest: 'Chụp cưới trọn gói hai nhà', stage: 'IN_PROGRESS', createdAt: wd(-100), assigneeId: 'nv-01' },
  ] as MockLead[],
  /** CR-25: the customers' timelines, oldest first */
  leadActivities: [
    { id: 'la-1', leadId: 'ld-2', channel: 'SYSTEM', content: 'Tạo khách, nhu cầu: Gói Kim Cương', actorName: 'Hương Sale', createdAt: addDays(today, -3) + 'T09:00:00' },
    { id: 'la-2', leadId: 'ld-2', channel: 'CALL', content: 'Khách hẹn thứ 7 qua xem váy', actorName: 'Hương Sale', createdAt: addDays(today, -2) + 'T15:30:00' },
    ...([
      [-100, '09:00', 'SYSTEM', 'Tạo khách, nhu cầu: Chụp cưới trọn gói hai nhà'],
      [-100, '09:05', 'CALL', 'Khách hỏi gói chụp Pre-wedding, cưới hai nhà cách nhau hơn 1 tháng'],
      [-96, '14:00', 'MEETING', 'Gặp tại studio: chốt 4 gói, khách muốn chụp ở Hồ Tây lúc bình minh'],
      [-95, '15:00', 'SYSTEM', 'Chuyển giai đoạn: Mới hỏi → Đang thực hiện (hợp đồng HD-105)'],
      [-95, '15:10', 'SYSTEM', 'Giao cho Tuấn Photo'],
    ] as const).map(([offset, time, channel, content], i) => ({
      id: `la-s${i}`, leadId: 'ld-6', channel, content, actorName: 'Hương Sale', createdAt: `${wd(offset)}T${time}:00`,
    })),
  ] as Array<LeadActivity & { leadId: string }>,

  transactions: [
    { id: 'trx-1', code: 'TRX-001', transactionDate: today, description: 'Thanh toán cọc hợp đồng Lê Hoàng C', type: 'INCOME', amount: 2_500_000, category: 'Doanh thu HĐ', contractId: 'hd-104', recordedBy: 'Quản Lý Studio' },
    { id: 'trx-2', code: 'TRX-002', transactionDate: addDays(today, -1), description: 'In album photobook khách Mai Huy', type: 'EXPENSE', amount: 1_200_000, category: 'Chi phí in ấn', supplierId: 'sup-3' },
    { id: 'trx-3', code: 'TRX-003', transactionDate: addDays(today, -2), description: 'Thuê xe di chuyển chụp Pre-wedding', type: 'EXPENSE', amount: 800_000, category: 'Chi phí vận hành' },
    { id: 'trx-4', code: 'TRX-004', transactionDate: addDays(today, -20), description: 'Thanh toán cọc hợp đồng HD-102', type: 'INCOME', amount: 10_000_000, category: 'Doanh thu HĐ', contractId: 'hd-102', recordedBy: 'Quản Lý Studio' },
    { id: 'trx-5', code: 'TRX-005', transactionDate: addDays(today, -40), description: 'Tất toán hợp đồng HD-103', type: 'INCOME', amount: 6_000_000, category: 'Doanh thu HĐ', contractId: 'hd-103', recordedBy: 'Quản Lý Studio' },
    { id: 'trx-6', code: 'TRX-006', transactionDate: wd(-95), description: 'Đặt cọc 30% hợp đồng HD-105', type: 'INCOME', amount: 9_180_000, category: 'Doanh thu HĐ', contractId: SAMPLE.contractId, recordedBy: 'Hương Sale' },
    { id: 'trx-7', code: 'TRX-007', transactionDate: wd(-60), description: 'Đợt 2 (50%) hợp đồng HD-105 sau khi nghiệm thu ảnh Pre-wedding', type: 'INCOME', amount: 15_300_000, category: 'Doanh thu HĐ', contractId: SAMPLE.contractId, recordedBy: 'Quản Lý Studio' },
  ] as MockTransaction[],

  /** CR-17: the studio's supplier book, like the backend's demo data plus a few */
  suppliers: [
    { id: 'sup-1', name: 'Công viên Hoa Hướng Dương', category: 'VENUE', contactName: 'Anh Bình', phone: '0903111222', hasZalo: true, address: 'Quận 7, TP.HCM',
      links: ['https://maps.google.com/?q=Quan+7'], notes: 'Đẹp nhất 6h–8h sáng, cuối tuần đông', rating: 4,
      prices: [{ name: 'Phí chụp ngoại cảnh', price: 300_000, unit: '/buổi' }, { name: 'Thuê lều thay đồ', price: 150_000, unit: '/buổi' }] },
    { id: 'sup-2', name: 'Nhà hàng tiệc cưới Hoa Sen', category: 'RESTAURANT', contactName: 'Chị Mai', phone: '0283822333', hasZalo: false, address: 'Quận 3, TP.HCM',
      links: [], notes: null, rating: 5, prices: [{ name: 'Mâm tiệc', price: 3_500_000, unit: '/bàn' }, { name: 'Phông chụp ảnh sảnh', price: 5_000_000, unit: '' }] },
    { id: 'sup-3', name: 'In ấn Photobook Sài Gòn', category: 'OTHER', contactName: 'Anh Khoa', phone: '0938444555', hasZalo: true, address: 'Quận 10, TP.HCM',
      links: ['https://facebook.com/photobooksg'], notes: 'Giao trong 5 ngày', rating: 3, prices: [{ name: 'Album 30x30, 20 trang', price: 1_200_000, unit: '/cuốn' }] },
    { id: 'sup-4', name: 'Hoa tươi Đà Lạt Garden', category: 'DECOR', contactName: 'Chị Thu', phone: '0977666555', hasZalo: true, address: 'Quận 1, TP.HCM',
      links: [], notes: 'Cổng hoa phải đặt trước 1 tuần', rating: 4, prices: [{ name: 'Cổng hoa tươi', price: 4_500_000, unit: '/bộ' }, { name: 'Hoa cầm tay cô dâu', price: 600_000, unit: '/bó' }] },
    { id: 'sup-5', name: 'Makeup Linh Nguyễn (cộng tác)', category: 'MAKEUP', contactName: 'Linh', phone: '0911222333', hasZalo: true, address: 'Gò Vấp, TP.HCM',
      links: [], notes: null, rating: null, prices: [{ name: 'Makeup người nhà', price: 400_000, unit: '/người' }] },
  ] as Supplier[],

  /** Newest last; the API returns them newest first */
  contractEvents: [] as Array<ContractEvent & { contractId: string }>,

  notifications: [
    { id: 'n-1', title: 'Khách hàng tới hạn thanh toán 💰', description: 'Khách "Lê Hoàng C" tới hạn thanh toán đợt 2 (10.000.000đ). Hãy nhắn Zalo nhắc nhở.', createdAt: minutesAgo(10), read: false },
    { id: 'n-2', title: 'Trùng lịch trang phục 👗', description: 'Váy "Vera Wang" đang được xếp cho 2 khách vào cùng tuần. Vui lòng kiểm tra lại.', createdAt: minutesAgo(120), read: false },
    { id: 'n-3', title: 'Lịch chụp ngày mai 📸', description: 'Có lịch trình vào ngày mai. Đã nhắc thợ chụp chuẩn bị thiết bị chưa?', createdAt: minutesAgo(300), read: true },
  ] as MockNotification[],

  settings: {
    name: 'LUMIÈRE STUDIOS',
    address: '123 Nguyễn Văn Linh, Q7, TP.HCM',
    taxCode: '0312345678',
    legalRepresentative: 'Nguyễn Văn A',
    bankInfo: 'Vietcombank - Chi nhánh HCM\nSTK: 0123456789\nChủ TK: NGUYEN VAN A',
    logo: null,
  } as StudioSettings,

  // Zalo OA of the studio (FN-ADM-SET-02); the mock keeps it connected so "Gửi Zalo" works in the demo
  zaloOa: { appId: 'demo-app', templateId: 'demo-template', hasAppSecret: true, hasRefreshToken: true, configured: true, accessTokenExpiresAt: null } as ZaloOaSettings,
  /** public link token → contract (FN-PUB-CONTR-01) */
  // /c/demo opens in demo mode without sharing first (the in-memory db resets on reload)
  shareLinks: { demo: { contractId: 'hd-102', expiresAt: '2099-12-31T00:00:00Z' } } as Record<string, { contractId: string; expiresAt: string }>,
  acceptedAt: {} as Record<string, string>,

  revenueByMonth: [40, 70, 45, 90, 65, 85, 100, 50, 75, 60, 80, 95].map((m, i) => ({ month: i + 1, amount: m * 1_000_000 })),
};

/**
 * Mock of the backend's CustomerStageSync (FN-ADM-CRM-03): the customer (same phone) is "in progress" once a
 * contract is effective, "completed" once all of their contracts are completed and "lost" once all are cancelled.
 */
export function syncCustomerStage(contract: Contract): void {
  const lead = db.leads.find((l) => l.phone === contract.phone);
  if (!lead || contract.status === 'DRAFT') return;
  const why = `hợp đồng ${contract.contractNumber}`;
  if (contract.status === 'CANCELLED') {
    const others = db.contracts.filter((c) => c.phone === lead.phone && c.status !== 'CANCELLED');
    if (others.every((c) => c.status === 'COMPLETED')) moveMockLead(lead, others.length ? 'COMPLETED' : 'LOST', why, null);
    return;
  }
  if (lead.stage === 'LOST' || lead.stage === 'NEW_LEAD' || lead.stage === 'IN_CONSULTATION' || lead.stage === 'AWAITING_DEPOSIT') moveMockLead(lead, 'IN_PROGRESS', why, null);
  // an abandoned draft isn't effective, so it doesn't keep the customer "in progress"
  const open = db.contracts.some((c) => c.phone === lead.phone && (c.status === 'DEPOSITED' || c.status === 'IN_PROGRESS'));
  if (contract.status === 'COMPLETED' && lead.stage === 'IN_PROGRESS' && !open) moveMockLead(lead, 'COMPLETED', why, null);
}

/** Mock of Contract.applyPayment (spec §1.6): first payment → DEPOSITED; COMPLETED needs paid in full AND delivered */
export function applyMockPayment(contract: Contract, amount: number): void {
  contract.paidAmount += amount;
  contract.remainingAmount = Math.max(0, contract.totalAmount - contract.paidAmount);
  if (contract.status === 'DRAFT') contract.status = 'DEPOSITED';
  // the shoot may have started before the deposit
  const started = db.bookings.some((b) => b.contractId === contract.id && (b.status === 'IN_PROGRESS' || b.status === 'COMPLETED'));
  if (contract.status === 'DEPOSITED' && started) contract.status = 'IN_PROGRESS';
  if (contract.remainingAmount === 0 && contract.deliveredAt) contract.status = 'COMPLETED';
  syncCustomerStage(contract);
}

/** What the mock stores of a customer; the rest of Lead is derived like the backend does (crm.api.ts) */
export type MockLead = Pick<Lead, 'id' | 'name' | 'phone' | 'hasZalo' | 'interest' | 'stage' | 'createdAt' | 'assigneeId'>;

const STAGE_NAMES: Record<LeadStage, string> = {
  NEW_LEAD: 'Mới hỏi', IN_CONSULTATION: 'Đang tư vấn', AWAITING_DEPOSIT: 'Chờ cọc', IN_PROGRESS: 'Đang thực hiện', COMPLETED: 'Đã hoàn thành', LOST: 'Đã mất',
};

/** Mock of the backend's LeadTimeline */
export function addLeadActivity(leadId: string, channel: LeadActivity['channel'], content: string, actorName: string | null): void {
  db.leadActivities.push({ id: nextId('la'), leadId, channel, content, actorName, createdAt: new Date().toISOString() });
}

/** Moves the customer and notes it, like LeadTimeline.moveTo; why = null for a move by hand */
export function moveMockLead(lead: MockLead, stage: LeadStage, why: string | null, actorName: string | null): void {
  if (lead.stage === stage) return;
  addLeadActivity(lead.id, 'SYSTEM', `Chuyển giai đoạn: ${STAGE_NAMES[lead.stage]} → ${STAGE_NAMES[stage]}${why ? ` (${why})` : ''}`, actorName);
  lead.stage = stage;
}

/** Mock of the backend's ContractHistory; actorName null = the customer */
export function addContractEvent(contractId: string, description: string, actorName: string | null): void {
  db.contractEvents.push({ contractId, at: new Date().toISOString(), actorName, description });
}

const LOGO = /^data:(image\/png|image\/jpeg);base64,[A-Za-z0-9+/]+={0,2}$/;

/** Same rule as the backend's StudioLogo: PNG/JPEG data URL, ≤ 200 KB decoded */
export function checkMockLogo(logo: string | null | undefined) {
  if (logo && (!LOGO.test(logo) || (logo.length - logo.indexOf(',') - 1) * 0.75 > MAX_LOGO_BYTES)) {
    throw new ApiError(400, 'BAD_REQUEST', 'Logo phải là ảnh PNG hoặc JPEG, tối đa 200 KB và 1024 px mỗi cạnh');
  }
}

/** A notification for the whole studio, or one for each of these accounts except whoever did it (FN-ADM-NOTI-01) */
export function mockNotify(title: string, description: string, to?: { userIds: Array<string | null | undefined>; actorId?: string }) {
  const recipients = to ? [...new Set(to.userIds)].filter((id): id is string => !!id && id !== to.actorId) : [undefined];
  recipients.forEach((recipientId) =>
    db.notifications.unshift({ id: nextId('n'), title, description, createdAt: new Date().toISOString(), read: false, recipientId }),
  );
}
