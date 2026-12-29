// Domain types mirror docs/features/detailed_functional_specification.md (Part B).
// Money is VND as a plain number; dates are ISO strings (YYYY-MM-DD).

/** ROLE_PLATFORM_ADMIN: owner of the platform, manages studios and belongs to none (ADR-0001) */
export type Role = 'ROLE_ADMIN' | 'ROLE_STAFF' | 'ROLE_PLATFORM_ADMIN';
/** Roles inside one studio (accounts screen, role matrix) */
export type StudioRole = Exclude<Role, 'ROLE_PLATFORM_ADMIN'>;

/** What a ROLE_STAFF account may do, one by one (CR-22, spec §1.5); labels and groups in constants/permissions.ts */
export type Permission =
  | 'DASHBOARD_VIEW'
  | 'PACKAGE_CREATE'
  | 'PACKAGE_UPDATE'
  | 'PACKAGE_TOGGLE'
  | 'PACKAGE_DELETE'
  | 'CONTRACT_CREATE'
  | 'CONTRACT_UPDATE'
  | 'CONTRACT_PAYMENT'
  | 'CONTRACT_DELIVER'
  | 'CONTRACT_CANCEL'
  | 'FINANCE_VIEW'
  | 'FINANCE_CREATE'
  | 'BOOKING_VIEW_ALL'
  | 'BOOKING_CREATE'
  | 'BOOKING_APPROVE'
  | 'ASSET_CREATE'
  | 'ASSET_RESERVE'
  | 'ASSET_APPROVE'
  | 'STAFF_CREATE'
  | 'TASK_MANAGE'
  | 'CUSTOMER_MANAGE'
  | 'CUSTOMER_ASSIGN'
  | 'SUPPLIER_MANAGE';

export interface AuthUser {
  id: string;
  name: string;
  email: string;
  role: Role;
  /** Temporary password: only change-password works until it is changed (FN-ADM-AUTH-01 step 6) */
  mustChangePassword: boolean;
  /** Staff profile linked to the account (v1.2.2); null = none */
  staffId: string | null;
  /** Everything for a manager */
  permissions: Permission[];
}

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
  user: AuthUser;
}

// --- Dashboard (FN-ADM-DASH-01) ---
export interface TrendMetric {
  trendPercentage: number;
  isIncrease: boolean;
}

export interface DashboardStats {
  monthlyRevenue: TrendMetric & { amount: number };
  activeContractsCount: TrendMetric & { value: number };
  pendingLeadsCount: TrendMetric & { value: number };
  costumeRentalRate: TrendMetric & { percentage: number };
}

export interface RevenuePoint {
  month: number; // 1-12
  amount: number;
}

// --- Bookings (FN-ADM-CAL-01/02/04) ---
// UPCOMING = waiting for confirmation ("Chờ xác nhận"), not a date filter (GLOSSARY: Pending Booking)
export type BookingStatus = 'UPCOMING' | 'IN_PROGRESS' | 'CONFIRMED' | 'COMPLETED' | 'CANCELLED';
export type CalendarView = 'day' | 'week' | 'month';

export interface StaffRef {
  id: string;
  name: string;
  role: string;
}

export interface Booking {
  id: string;
  date: string;
  time: string; // HH:mm (24h)
  clientName: string;
  phone?: string;
  type: string;
  packageName: string;
  venueAddress?: string;
  status: BookingStatus;
  assignedStaff: StaffRef[];
  contractId?: string | null;
  contractNumber?: string | null;
  /** Account that created the booking (CR-26); null for old bookings */
  createdById?: string | null;
  /** CR-33: the work to do at this session, for the assigned staff */
  description?: string | null;
}

export interface CreateBookingRequest {
  clientName: string;
  phone?: string;
  servicePackageId?: string;
  type: string;
  eventDate: string;
  eventTime: string;
  venueAddress?: string;
  staffIds: string[];
  /** v1.1 (FN-ADM-CRM-03): the contract's phone and package fill the blanks */
  contractId?: string;
  leadId?: string;
  /** CR-33: up to 1000 characters; blank = none */
  description?: string;
}

/** Statuses settable through PATCH /bookings/{id}/status (cancelling has its own endpoint) */
export type BookingProgressStatus = 'CONFIRMED' | 'IN_PROGRESS' | 'COMPLETED';

// --- Packages ---
export interface ServicePackage {
  id: string;
  name: string;
  type: string;
  price: number;
  features: string[];
  isActive: boolean;
}

export type CreatePackageRequest = Omit<ServicePackage, 'id' | 'isActive'>;

// --- Assets (FN-ADM-ASSET-01) ---
export type AssetCategory = 'DRESS' | 'SUIT' | 'CAMERA_EQUIPMENT';
export type AssetStatus = 'AVAILABLE' | 'IN_USE' | 'MAINTENANCE';

export interface Asset {
  id: string;
  code: string;
  name: string;
  category: AssetCategory;
  size: string;
  status: AssetStatus;
  /** Marked broken by hand (CR-27), unlike MAINTENANCE from the cleaning days */
  outOfService: boolean;
  nextBookingDate: string | null;
  maintenanceBufferDays: number;
}

// --- Reservations (FN-ADM-ASSET-03/04, CR-27) ---
/** PENDING: made without ASSET_APPROVE, holds the item until approved or rejected */
export type ReservationStatus = 'PENDING' | 'CONFIRMED' | 'PICKED_UP' | 'RETURNED' | 'CANCELLED';

export interface Reservation {
  id: string;
  assetId: string;
  assetCode: string;
  assetName: string;
  bookingId: string | null;
  /** The contract, or the booking's contract */
  contractId: string | null;
  contractNumber: string | null;
  clientName: string | null;
  startDate: string;
  /** The real return date once RETURNED */
  endDate: string;
  /** endDate + cleaning days */
  lockEndDate: string;
  status: ReservationStatus;
  createdById: string | null;
  pickedUpAt: string | null;
  pickedUpByName: string | null;
  returnNote: string | null;
}

/** At most one of bookingId, contractId, leadId */
export interface ReserveRequest {
  assetId: string;
  rentalStartDate: string;
  rentalEndDate: string;
  bookingId?: string;
  contractId?: string;
  leadId?: string;
}

export interface AssetAvailability {
  id: string;
  code: string;
  name: string;
  size: string;
  available: boolean;
  /** null when not available = out of service */
  busyUntil: string | null;
  conflictReason: string | null;
}

export interface ReturnRequest {
  returnDate: string;
  condition: 'OK' | 'NEEDS_REPAIR';
  note?: string;
}

/** What needs doing today */
export interface Handover {
  pending: Reservation[];
  toPickup: Reservation[];
  toReturn: Reservation[];
  overdueReturns: Reservation[];
}

export interface AssetConflict {
  assetCode: string;
  assetName: string;
  date: string;
  message: string;
}

export type CreateAssetRequest = Omit<Asset, 'id' | 'status' | 'outOfService' | 'nextBookingDate'>;

/** CR-19 (FN-ADM-ASSET-05): import from a CSV / Excel file; apply = false only previews */
export interface AssetImportRequest {
  fileName: string;
  /** The file, base64 */
  content: string;
  apply: boolean;
  updateExisting: boolean;
  /** .xlsx: the sheets to read; omitted = every sheet laid out like the template */
  sheets?: string[];
}
/** A sheet of the file (a CSV is one sheet, name null); rows = data rows, 1001 means "more than 1000" */
export interface AssetImportSheet {
  name: string | null;
  matches: boolean;
  rows: number;
  selected: boolean;
}
export type AssetImportStatus = 'NEW' | 'UPDATE' | 'SKIP' | 'ERROR';
export interface AssetImportRow {
  sheet: string | null;
  /** Line in the sheet, the header being 1 */
  row: number;
  code: string;
  name: string;
  category: AssetCategory | null;
  size: string;
  maintenanceBufferDays: number | null;
  status: AssetImportStatus;
  error: string | null;
}
export interface AssetImportResult {
  applied: boolean;
  created: number;
  updated: number;
  skipped: number;
  errors: number;
  /** The sheets read hold over 1000 rows: the preview has the sheets but no rows */
  tooManyRows: boolean;
  sheets: AssetImportSheet[];
  rows: AssetImportRow[];
}

// --- Staff ---
export type StaffWorkStatus = 'WORKING' | 'ON_LEAVE';

export interface StaffMember {
  id: string;
  code: string;
  name: string;
  position: string;
  phone: string;
  workStatus: StaffWorkStatus;
  completedThisMonth: number;
  /** Email of the login account linked to this profile (v1.2.2); null = none */
  accountEmail: string | null;
}

export interface StaffTask {
  id: string;
  staffId: string;
  title: string;
  dueDate: string;
  notes?: string;
  completed: boolean;
}

export type CreateStaffRequest = Pick<StaffMember, 'name' | 'phone' | 'position'>;
export type CreateTaskRequest = Pick<StaffTask, 'staffId' | 'title' | 'dueDate' | 'notes'>;

// --- CRM (FN-ADM-CRM-01) ---
export type LeadStage = 'NEW_LEAD' | 'IN_CONSULTATION' | 'AWAITING_DEPOSIT' | 'IN_PROGRESS' | 'COMPLETED' | 'LOST';

export interface Lead {
  id: string;
  name: string;
  phone: string;
  hasZalo: boolean;
  interest: string;
  stage: LeadStage;
  createdAt: string;
  /** From the main contract: the next wedding date, else the latest past one */
  eventDate: string | null;
  /** CR-25: staff profile looking after the customer; null = not handed to anyone */
  assigneeId: string | null;
  assigneeName: string | null;
  /** The contract giving eventDate, else the newest; cancelled ones don't count */
  contract: ContractRef | null;
  contractCount: number;
}

export interface ContractRef {
  id: string;
  contractNumber: string;
  status: ContractStatus;
  totalAmount: number;
  paidAmount: number;
  eventDate: string | null;
}

export type ContactChannel = 'CALL' | 'ZALO' | 'MEETING' | 'NOTE';

export interface LeadActivity {
  id: string;
  /** SYSTEM = written by the app (created, stage moved, handed over) */
  channel: ContactChannel | 'SYSTEM';
  content: string;
  actorName: string | null;
  createdAt: string;
}

/** GET /admin/crm/customers/{id} (FN-ADM-CRM-02) */
export interface CustomerProfile extends Lead {
  /** Every contract, cancelled ones too, newest first */
  contracts: ContractRef[];
  bookings: Booking[];
  /** Newest first */
  activities: LeadActivity[];
}

export type CreateLeadRequest = Pick<Lead, 'name' | 'phone' | 'hasZalo' | 'interest'>;

// --- Contracts (FN-ADM-CONTR-01/02) ---
// COMPLETED = paid in full AND delivered (spec §1.6); paid in full alone is remainingAmount === 0
export type ContractStatus = 'DRAFT' | 'DEPOSITED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';

/** One package of a contract; name and benefits as agreed, not as the package is today (CR-14) */
export interface ContractItem {
  servicePackageId: string | null;
  packageName: string;
  features: string[];
  unitPrice: number;
  /** CR-29: whole percent off this line, 0–100 */
  discountPercent: number;
  /** unitPrice after the discount; the contract total is the sum of these */
  amount: number;
}

export interface Contract {
  id: string;
  contractNumber: string;
  customerName: string;
  phone: string;
  hasZalo: boolean;
  items: ContractItem[];
  /** sum of the items */
  totalAmount: number;
  paidAmount: number;
  remainingAmount: number;
  contractDate: string;
  /** Wedding day, or the day rented items are used; null only on contracts before CR-01, like customerAddress */
  eventDate: string | null;
  customerAddress: string | null;
  status: ContractStatus;
  notes?: string;
  /** ISO timestamp of "Xác nhận bàn giao"; set with remainingAmount > 0 = delivered but still owing */
  deliveredAt?: string | null;
  /** CR-32: who looks after the contract's customer (read-only); null = nobody yet */
  assigneeName?: string | null;
}

/** What the create and edit forms share; servicePackageId is null only on an old line kept by an edit */
interface ContractInput {
  customerName: string;
  phone: string;
  customerAddress: string;
  eventDate: string;
  items: Array<{ servicePackageId: string | null; unitPrice: number; discountPercent?: number }>;
  notes?: string;
}

export interface CreateContractRequest extends ContractInput {
  depositAmount: number;
}

/** refundAmount: exactly what the customer paid above the new total, else 409 REFUND_NOT_CONFIRMED */
export interface UpdateContractRequest extends ContractInput {
  version: number;
  refundAmount: number;
}

export interface ContractPaymentRequest {
  amount: number;
  transactionDate: string;
  description: string;
}

export interface CancelContractRequest {
  version: number;
  reason: string;
  refundAmount: number;
}

/** An INCOME, or an EXPENSE that gave money back */
export interface ContractPayment {
  code: string;
  transactionDate: string;
  type: TransactionType;
  amount: number;
  description: string;
  /** null on entries from before CR-21 */
  recordedBy: string | null;
}

export interface ContractEvent {
  at: string;
  /** null = the customer, on the public page */
  actorName: string | null;
  description: string;
}

export interface ContractDetail {
  contract: Contract;
  /** Sent back by edit and cancel; 409 CONCURRENT_MODIFICATION when someone changed the contract since */
  version: number;
  acceptedAt: string | null;
  shareExpiresAt: string | null;
  payments: ContractPayment[];
  history: ContractEvent[];
  /** Its sessions by date and time, cancelled ones too (CR-15); without BOOKING_VIEW_ALL only the caller's own */
  bookings: Booking[];
}

// --- Financials (FN-ADM-FIN-01) ---
export type TransactionType = 'INCOME' | 'EXPENSE';

export interface Transaction {
  id: string;
  code: string;
  transactionDate: string;
  description: string;
  type: TransactionType;
  amount: number;
  category: string;
  contractId?: string | null;
  /** CR-17: who an expense was paid to (FN-ADM-FIN-01); null when not linked */
  supplierId?: string | null;
  supplierName?: string | null;
}

export interface FinancialSummary {
  periodLabel: string;
  totalIncome: number;
  totalExpense: number;
  netProfit: number;
}

export type CreateTransactionRequest = Omit<Transaction, 'id' | 'code' | 'supplierName'>;

// --- Supplier book (FN-ADM-SUP-01, CR-17) ---
export type SupplierCategory = 'VENUE' | 'RESTAURANT' | 'MEDIA' | 'MAKEUP' | 'DECOR' | 'OTHER';

export interface SupplierPrice {
  name: string;
  price: number;
  /** e.g. "/buổi"; "" when none */
  unit: string;
}

export interface Supplier {
  id: string;
  name: string;
  category: SupplierCategory;
  contactName: string | null;
  phone: string | null;
  hasZalo: boolean;
  /** Address or area */
  address: string | null;
  links: string[];
  notes: string | null;
  /** Internal rating 1-5, null = not rated */
  rating: number | null;
  prices: SupplierPrice[];
}

export type SupplierRequest = Omit<Supplier, 'id'>;

// --- Misc ---
export interface AppNotification {
  id: string;
  title: string;
  description: string;
  createdAt: string;
  read: boolean;
}

export interface StudioSettings {
  name: string;
  address: string;
  taxCode: string;
  legalRepresentative: string;
  bankInfo: string;
  /** v1.1.3: Zalo number couples open from the WedPlanner app (FN-SVC-02); empty = no Zalo link */
  zaloPhone?: string | null;
  /** data URL (PNG/JPEG ≤ 200 KB); the form always sends the current one, null removes it */
  logo: string | null;
}

export interface SearchResult {
  id: string;
  label: string;
  kind: 'customer' | 'contract' | 'lead';
}

// Standard response envelope (spec section 1.2)
export interface ApiResponse<T> {
  success: boolean;
  code: string;
  message: string;
  data: T;
  errors?: unknown[];
}

// --- Login accounts (FN-ADM-USER-01) ---
export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface UserAccount {
  id: string;
  email: string;
  name: string;
  role: StudioRole;
  staffId: string | null;
  staffName: string | null;
  /** Code and position of the linked staff profile (v1.2.2) */
  staffCode: string | null;
  staffPosition: string | null;
  isActive: boolean;
  lastLoginAt: string | null;
  /** Everything for a manager */
  permissions: Permission[];
}

/** temporaryPassword is shown once and never again */
export interface CreatedAccount {
  user: UserAccount;
  temporaryPassword: string;
}

export interface CreateUserRequest {
  email: string;
  name: string;
  role: StudioRole;
  staffId: string | null;
  /** A staff account without staffId gets a new profile with this phone (CR-24) */
  phone?: string | null;
  /** Staff only; left out = the "Nhân viên" template */
  permissions?: Permission[];
}

export type UpdateUserRequest = Pick<UserAccount, 'name' | 'role' | 'isActive' | 'staffId' | 'permissions'>;

// --- Zalo sharing & public contract page (FN-ADM-CONTR-01 endpoint 3, FN-PUB-CONTR-01, FN-ADM-SET-02) ---
export interface ShareResult {
  /** masked, e.g. 0901***222 */
  sentTo: string;
  publicUrl: string;
  shareExpiresAt: string;
}

export interface ZaloOaSettings {
  appId: string | null;
  templateId: string | null;
  hasAppSecret: boolean;
  hasRefreshToken: boolean;
  configured: boolean;
  accessTokenExpiresAt: string | null;
}

/** appSecret / refreshToken: empty keeps the stored value (they are never sent back) */
export interface UpdateZaloOaRequest {
  appId: string;
  appSecret: string;
  refreshToken: string;
  templateId: string;
}

export interface Installment {
  label: string;
  percent: number;
  amount: number;
}

export interface PublicContract {
  contractNumber: string;
  studio: { name: string; address: string; bankInfo: string; logo: string | null };
  customerName: string;
  /** masked */
  phone: string;
  items: Array<Omit<ContractItem, 'servicePackageId'>>;
  totalAmount: number;
  paidAmount: number;
  remainingAmount: number;
  installments: Installment[];
  eventDate: string | null;
  status: ContractStatus;
  acceptedAt: string | null;
  /** CR-18: sessions not cancelled, by date and time; no staff */
  sessions: PublicSession[];
}

export interface PublicSession {
  date: string;
  time: string;
  type: string;
  address: string | null;
  status: BookingStatus;
}

// --- Platform: studios (FN-PLT-01..03, ADR-0001) ---
export type StudioStatus = 'ACTIVE' | 'SUSPENDED';

export interface Studio {
  id: string;
  name: string | null;
  logo: string | null;
  status: StudioStatus;
  subscriptionExpiresAt: string | null;
  /** active and not past the subscription: its people can sign in */
  usable: boolean;
  adminCount: number;
  createdAt: string;
}

export interface NewStudioAdmin {
  email: string;
  name: string;
}

/** FN-PLT-01: 1–10 managers; blank contract details stay "Chưa cập nhật" */
export interface CreateStudioRequest {
  name: string;
  subscriptionExpiresAt: string | null;
  logo: string | null;
  address?: string;
  taxCode?: string;
  legalRepresentative?: string;
  bankInfo?: string;
  admins: NewStudioAdmin[];
}

export interface CreatedStudio {
  studio: Studio;
  admins: CreatedAccount[];
}

/** FN-PLT-02: name/logo left out = keep; logo '' = remove */
export interface UpdateStudioRequest {
  status: StudioStatus;
  subscriptionExpiresAt: string | null;
  name?: string;
  logo?: string | null;
}
