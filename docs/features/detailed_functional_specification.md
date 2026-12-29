# TÀI LIỆU ĐẶC TẢ CHI TIẾT CHỨC NĂNG (DETAILED FUNCTIONAL SPECIFICATION)
**Dự án:** Wedding Event & Studio Management Monorepo Platform  
**Phiên bản:** 1.2.19  
**Mục tiêu:** Cung cấp thông số kỹ thuật, quy tắc nghiệp vụ (Business Rules), Schema Request/Response và quy trình xử lý chi tiết từng function cho AI Agent / Kỹ sư phần mềm triển khai mã nguồn chính xác 100%.

**Ký hiệu trạng thái triển khai** (gắn ở đầu mỗi function phía Admin):
* ✅ **Đã triển khai** — đã có trong `admin-console/backend` + `frontend`, spec này mô tả đúng hành vi hiện tại.
* ⚠️ **Thay đổi** — đã triển khai nhưng spec v1.1 thay đổi hành vi; phần thay đổi được đánh dấu *(v1.1)*.
* 🆕 **Mới** — chưa triển khai.

### Lịch sử thay đổi
| Phiên bản | Nội dung |
| :--- | :--- |
| 1.0.0 | Bản đầu tiên. |
| 1.1.0 | **Nhóm A — làm rõ spec:** vòng đời trạng thái Hợp đồng/Lịch hẹn/Lead (§1.6); xác thực Admin tách `/api/v1/admin/auth/**`, thu hồi token, đăng xuất (Module 5A); ma trận phân quyền (§1.5); danh mục mã lỗi (§1.3); công thức KPI chống chia cho 0; bộ đệm bảo dưỡng kiểm tra hai chiều; bổ sung các endpoint đã có nhưng chưa được đặc tả (gói dịch vụ, nhân sự, thông báo, tìm kiếm, cài đặt). **Nhóm B — tính năng mới:** UI giữ lịch trang phục, hành trình khách hàng liền mạch, lịch thanh toán 30/50/20 + nhắc nợ, sửa/hủy, quản lý tài khoản, trang hợp đồng công khai, tự phục vụ cho nhân viên, phân trang & điều hướng tìm kiếm, yêu cầu phi chức năng (§3). |
| 1.1.1 | Đối chiếu với mã nguồn: các mục chưa có trong code được gắn *(v1.1)* (JWT claim `typ`, kết quả tìm kiếm `contract`/`lead`, `completedThisMonth` tính đến hôm nay, địa chỉ Bên A); bổ sung endpoint mobile đang dùng nhưng chưa đặc tả (FN-AUTH-04, FN-PLAN-05, FN-SVC-02, FN-NOTI-01) và `budgetItems`/`tasks` trong FN-PLAN-02. |
| 1.1.2 | Triển khai `client-console/backend` (Phần A): bảng mã lỗi phía mobile (§1.3); `users.role` để trống tới khi chọn vai trò, vai trò chỉ chọn một lần (FN-AUTH-03); kế hoạch `DRAFT` không tính là có kế hoạch; quy tắc OTP/gửi lại mã (FN-AUTH-02); `providerId` trong FN-SVC-01; mặc định ngày cưới và lỗi dịch vụ AI (FN-PLAN-03); quy tắc mã kết nối (FN-PLAN-04); người nhận hợp lệ và thông báo khi offline (FN-MSG-01); làm tròn `progressPercentage`. |
| 1.1.3 | Không gian Vendor (Module 4B): yêu cầu báo giá → dự án Vendor, dashboard và gói của Vendor (FN-VND-01..05), trạng thái `QuoteRequestStatus`/`VendorProjectStatus` (§1.6), mã lỗi `PACKAGE_NOT_QUOTABLE`, `QUOTE_ALREADY_OPEN` (§1.3). Bảo mật tài khoản mobile: email mới chờ xác nhận (`pendingEmail`, FN-AUTH-04), mã OTP gắn với địa chỉ nhận và tối đa 5 mã/giờ (FN-AUTH-02), Google chỉ nhận email đã xác thực và không gộp vào tài khoản chưa xác thực. FN-ADM-CRM-03: khách chuyển `IN_PROGRESS` khi hợp đồng nhận cọc, không phải khi tạo hợp đồng nháp (khớp sơ đồ). Hợp đồng `DEPOSITED` không có lịch hẹn (chỉ thuê váy) bàn giao được trực tiếp. Duyệt Module 4B: Vendor tạo/sửa gói và giảm giá (`discountPrice`), doanh thu Vendor chỉ tính dự án `COMPLETED`, Cặp đôi xin hủy dự án và Vendor duyệt, gói Studio và Vendor liên hệ qua Zalo (`zaloUrl`; số Studio `zaloPhone` FN-ADM-SET-01, số Vendor = SĐT tài khoản), chat Cặp đôi–Studio/Vendor (FN-MSG-01) tạm ẩn trên app, thanh toán Cặp đôi–Vendor ngoài app. Thuật ngữ thống nhất trong `GLOSSARY.md`. |
| 1.1.4 | Đối chiếu Phần A với `docs/api/client-api.yml` (sinh từ code). Thêm FN-AUTH-05 (đăng nhập Google) và FN-AUTH-06 (`/auth/me`) đúng như đang chạy; đặc tả mới FN-AUTH-07 làm mới phiên và đăng xuất trên mobile (refresh token xoay vòng, bảng `refresh_tokens`). Đối tượng `user` có đủ `phone`, `avatarUrl`, `pendingEmail`. Envelope: `data` vắng mặt khi không có giá trị (FN-PLAN-02 chưa có kế hoạch). Ghi các quy tắc code đang áp dụng: FN-PLAN-01 (tối đa 30 danh mục), FN-GUEST-01/02 (`tableNumber`, `notes`, giới hạn độ dài, lọc), FN-VND-04 (phân trang phía Cặp đôi, giá trị trạng thái, thông báo khi từ chối yêu cầu hủy). FN-VND-03: khi chốt, địa điểm gửi kèm cập nhật địa điểm; ngày gửi kèm chỉ dùng khi yêu cầu chưa có ngày. `sort=` (§1.2) và `TOO_MANY_REQUESTS` (§1.3) ghi rõ là chưa làm. |
| 1.1.5 | Thông báo đẩy qua Firebase Cloud Messaging: đăng ký thiết bị (FN-NOTI-02, bảng `device_tokens`), mọi thông báo FN-NOTI-01 đồng thời được push, FN-PLAN-05 gửi sự kiện `plan_updated` cho bạn đời. Hướng dẫn tạo project Google Cloud/Firebase: `docs/setup/google-cloud-firebase.md`. |
| 1.1.6 | FN-ADM-USER-01 quản lý tài khoản đăng nhập ✅ (mã lỗi mới `STAFF_ALREADY_LINKED`, PATCH gửi đủ trường, migration V16: `must_change_password`, `last_login_at`, mỗi nhân sự tối đa một tài khoản). FN-ADM-AUTH-01 bước 5–6 (`last_login_at`, mật khẩu tạm bắt đổi → `403 PASSWORD_CHANGE_REQUIRED`) và FN-ADM-AUTH-04 ✅. Nhật ký thao tác cho tài khoản chờ §3.2. |
| 1.1.7 | Gửi hợp đồng qua Zalo thật: FN-ADM-CONTR-01 endpoint 3 ✅ qua Zalo OA riêng của từng studio (FN-ADM-SET-02 mới), FN-PUB-CONTR-01 trang hợp đồng công khai (xem, PDF, đồng ý; VietQR chưa làm), migration V17, mã lỗi `ZALO_OA_NOT_CONFIGURED`, `ZALO_OA_AUTH_FAILED`, `ZALO_SEND_FAILED`. Chia sẻ lại thay link. Gateway giới hạn `/api/v1/public/` 30 request/phút/IP. |
| 1.2.0 | **Nhiều studio** (ADR-0001): một DB chung, `studio_id` trên dữ liệu studio, Hibernate `@TenantId` lọc tự động; vai trò `ROLE_PLATFORM_ADMIN` và Module 5B (FN-PLT-01..03: tạo, tạm ngưng/gia hạn studio, thêm quản lý); mã lỗi `STUDIO_SUSPENDED`; JWT claim `studioId`; mã `NV-/HD-/TRX-` đánh số riêng từng studio (`studio_counters`, `HD-%03d`); `studio_settings` theo studio; tài khoản đầu tiên của DB mới là platform admin; danh mục mobile gồm gói của mọi studio đang hoạt động. Migration V18 gán toàn bộ dữ liệu cũ cho studio đầu tiên. |
| 1.2.1 | Tạo studio đầy đủ: FN-PLT-01 nhận `admins` (1–10 quản lý), thông tin hợp đồng tuỳ chọn và `logo`, trả `admins[]`; FN-PLT-02 sửa thêm `name`, `logo`; logo studio (PNG/JPEG ≤ 200 KB, migration V19) ở FN-ADM-SET-01, menu trái, PDF hợp đồng và FN-PUB-CONTR-01. Vẫn hai quyền trong studio. |
| 1.2.2 | Góp ý studio đợt 1 (`docs/features/change-requests/2026-12-14-studio-feedback.md`: CR-26, CR-24, CR-20; CR-28 chỉ giao diện): lịch hẹn lưu người tạo (migration V20, `createdById`), nhân viên thấy lịch mình tạo và không tự duyệt lịch đang chờ (FN-ADM-CAL-01/02/04); `user.staffId` (FN-ADM-AUTH-01); tài khoản nhân viên luôn gắn hồ sơ nhân sự, `phone`, `staffCode`, `staffPosition` (FN-ADM-USER-01), `accountEmail` (FN-ADM-STAFF-01); sửa và xóa gói, mã lỗi `PACKAGE_IN_USE` (FN-ADM-PKG-01); hợp đồng giữ bản chụp danh sách quyền lợi (migration V21, FN-ADM-CONTR-01). |
| 1.2.3 | **Phân quyền theo từng tài khoản** (CR-22 phần 1): tài khoản `ROLE_STAFF` có danh sách quyền riêng (`permissions`, bảng `user_permissions`, migration V22), Quản lý bật/tắt từng quyền; mẫu Leader và Nhân viên; §1.5 viết lại, `permissions` trong FN-ADM-USER-01 và FN-ADM-AUTH-01/03. Vẫn hai vai trò trong studio. |
| 1.2.4 | **Duyệt lịch và thông báo theo người nhận** (CR-22 phần 2): lịch do người có quyền duyệt tạo thì được duyệt sẵn (FN-ADM-CAL-02), từ chối lịch kèm lý do (FN-ADM-CAL-05), thông báo riêng cho từng người (FN-ADM-NOTI-01), báo người được giao việc (FN-ADM-STAFF-02). Không đổi cấu trúc DB. |
| 1.2.5 | **Ngày cưới trên hợp đồng** (CR-01): `eventDate` và `customerAddress` bắt buộc khi tạo hợp đồng (FN-ADM-CONTR-02, migration V23), địa chỉ in vào Bên A (FN-ADM-CONTR-01), ngày cưới trên thẻ khách (FN-ADM-CRM-01) và trang hợp đồng công khai (FN-PUB-CONTR-01). |
| 1.2.6 | **Một hợp đồng nhiều gói** (CR-14): `items[]` thay `servicePackageId`/`packageName`, tổng tiền tự cộng từ các dòng (FN-ADM-CONTR-02, bảng `contract_items` thay `contract_features`, migration V24); bản in và trang công khai liệt kê từng gói (FN-ADM-CONTR-01, FN-PUB-CONTR-01); lịch hẹn của hợp đồng chọn một trong các gói đó (FN-ADM-CAL-02). |
| 1.2.7 | CR-21: xem chi tiết hợp đồng kèm phiếu thu và lịch sử (`GET /contracts/{id}`); sửa được cả gói và tiền khi chưa `COMPLETED`/`CANCELLED` (thay quy tắc chỉ sửa khi `DRAFT`), tự ghi phiếu hoàn tiền khi tổng mới thấp hơn số đã trả; ghi thu từ hợp đồng; hủy hợp đồng; khách `LOST` và `?includeLost=true`. Quyền mới `CONTRACT_UPDATE`, `CONTRACT_PAYMENT`, `CONTRACT_CANCEL` (§1.5); mã lỗi `REFUND_NOT_CONFIRMED`, `REFUND_EXCEEDS_PAID` (§1.3). Migration V25: bảng `contract_events`, cột `payment_transactions.recorded_by`. |
| 1.2.8 | **Lịch trình của hợp đồng** (CR-15): `bookings[]` trong chi tiết hợp đồng (FN-ADM-CONTR-02), `contractNumber` của lịch hẹn và mốc ngày cưới trên lịch (FN-ADM-CAL-01). Không đổi cấu trúc DB. |
| 1.2.9 | **Lịch sử dụng đồ** (CR-27): giữ lịch gắn với lịch hẹn, hợp đồng hoặc khách; chờ duyệt và quyền mới `ASSET_APPROVE` (§1.5); tra cứu đồ trống, lịch từng món (FN-ADM-ASSET-03); giao và nhận trả (FN-ADM-ASSET-04); đánh dấu món hỏng/đã sửa (FN-ADM-ASSET-02). `ReservationStatus` thêm `PENDING`, `PICKED_UP`, `RETURNED` (§1.6). Migration V26. |
| 1.2.10 | **Khách theo dõi lịch trình và thanh toán** (CR-18): trang hợp đồng công khai (FN-PUB-CONTR-01) thêm `sessions[]` (các buổi chưa hủy, không có tên nhân sự), đếm ngược ngày cưới và trạng thái từng đợt thanh toán. Không đổi dữ liệu. |
| 1.2.11 | **Người phụ trách khách và hồ sơ khách** (CR-25): khách có `assignee` (nhân sự), quyền mới `CUSTOMER_ASSIGN` (§1.5); thẻ Kanban hiện người phụ trách và hợp đồng chính (FN-ADM-CRM-01); hồ sơ khách, sửa khách, ghi chú liên hệ và dòng thời gian (FN-ADM-CRM-02 ✅, trừ xóa khách). Migration V27. |
| 1.2.12 | **Danh bạ nhà cung cấp** (CR-17): FN-ADM-SUP-01 mới, quyền `SUPPLIER_MANAGE` (§1.5); phiếu chi chọn được nhà cung cấp (`supplierId`, FN-ADM-FIN-01); form lịch hẹn điền địa chỉ từ danh bạ (FN-ADM-CAL-02). Migration V28. |
| 1.2.13 | **Nhập kho từ file** (CR-19): FN-ADM-ASSET-05 mới, `POST /assets/import` xem trước rồi nhập file `.csv`/`.xlsx`, bỏ qua hoặc cập nhật món trùng mã. Không đổi database. |
| 1.2.14 | **CR-36:** mã Trang phục/Thiết bị là chữ tự do tối đa 20 ký tự, giữ nguyên như nhập, không trùng (không phân biệt hoa thường) — khi thêm tay (FN-ADM-ASSET-02) lẫn khi nhập file (FN-ADM-ASSET-05). |
| 1.2.15 | **CR-30:** giữ đồ cho một khách đang có hợp đồng (nháp, đã cọc, đang thực hiện) gắn thẳng vào hợp đồng mới nhất đó; đồ giữ của một hợp đồng gồm cả lượt đã giữ cho khách của hợp đồng (FN-ADM-ASSET-01, giữ lịch). |
| 1.2.16 | **CR-32:** hợp đồng có `assigneeName` (chỉ đọc) = người phụ trách khách của hợp đồng; tab Thông tin hiện "Người phụ trách" (FN-ADM-CONTR-02). |
| 1.2.17 | **CR-35:** đổi giai đoạn khách: khách của người khác chỉ người phụ trách hoặc người có `CUSTOMER_ASSIGN` đổi được (`403`); khách có hợp đồng đã cọc không về được các giai đoạn trước cọc (`409`) (FN-ADM-CRM-01). |
| 1.2.18 | **CR-33:** lịch hẹn có `description` (mô tả công việc, ≤ 1000 ký tự, migration V29), hiện trên lịch, trong tab Lịch trình của hợp đồng và trong thông báo; nội dung thông báo dài quá 500 ký tự được cắt (FN-ADM-CAL-01/02). |
| 1.2.19 | **CR-29:** giảm giá % riêng cho từng gói của hợp đồng: `items[].discountPercent` (số nguyên 0–100, migration V30), `items[].amount` = đơn giá sau giảm, làm tròn đến đồng; tổng = tổng các `amount`; hiện ở form, chi tiết, bản in, trang khách và lịch sử (FN-ADM-CONTR-01/02/04). |

---

## 1. QUY ƯỚC CHUNG (CONVENTIONS & STANDARDS)

### 1.1. Chuẩn dữ liệu
* Tiền tệ: `VND`, số nguyên không có phần thập phân (`NUMERIC(15,0)` trong DB, `BigDecimal` trên Backend, `number` trên Frontend). Khi chia tỉ lệ phần trăm, làm tròn `HALF_UP` về đồng; phần chênh lệch làm tròn dồn vào đợt/hạng mục cuối cùng để tổng luôn khớp.
* Ngày giờ: ISO 8601 (`YYYY-MM-DDTHH:mm:ssZ`), Ngày: `YYYY-MM-DD`, Giờ trong ngày: `HH:mm` (24h).
* Múi giờ nghiệp vụ: **`Asia/Ho_Chi_Minh`** — "hôm nay", "tháng này", hạn thanh toán, job nhắc nợ đều tính theo múi giờ này.
* ID: `UUIDv4` cho toàn bộ bảng. Mã nghiệp vụ hiển thị **đánh số riêng từng studio** (bảng `studio_counters`, ADR-0001; mỗi studio bắt đầu từ `001`): Nhân sự `NV-001`, Hợp đồng `HD-001`, Giao dịch `TRX-001`; unique theo `(studio_id, mã)`, Trang phục/Thiết bị nhập tay theo cách đặt mã của từng studio: chữ tự do 1–20 ký tự, giữ nguyên như nhập, không trùng trong studio (so không phân biệt hoa thường; ví dụ `VAY-001`) *(v1.2.14, CR-36)*.
* Số điện thoại Việt Nam: `^(03|05|07|08|09)\d{8}$`.

### 1.2. Quy chuẩn phản hồi RESTful API
```json
// Thành công:
{
  "success": true,
  "code": "SUCCESS",
  "message": "Thao tác thành công",
  "data": { ... }
}
// Thất bại:
{
  "success": false,
  "code": "ERROR_CODE_NAME",
  "message": "Mô tả lỗi chi tiết cho người dùng (tiếng Việt)",
  "errors": [ { "field": "phone", "message": "Số điện thoại không hợp lệ" } ]
}
```
* `POST` tạo mới trả `201 Created`; các thao tác khác trả `200 OK`.
* *(v1.1.4)* Trường không có giá trị **bị lược khỏi envelope** (`data`, `errors`, `message` khi rỗng): ví dụ "`data: null`" trong spec nghĩa là response **không có** trường `data`; client coi trường vắng mặt như `null`. Trường bên trong `data` vẫn có mặt với giá trị `null`.
* **Phân trang** *(v1.1)* — áp dụng cho các endpoint danh sách có thể tăng không giới hạn (giao dịch, hợp đồng, khách hàng dạng danh sách, thông báo, tài khoản, nhật ký):
  * Query: `?page=0&size=20` (`page` bắt đầu từ 0, `size` 1–100, mặc định 20; ngoài khoảng → `400`). Thứ tự do từng endpoint quy định. *(v1.2 — chưa làm)* tham số `sort=createdAt,desc`; hiện chưa endpoint nào nhận `sort`.
  * `data`: `{ "items": [...], "page": 0, "size": 20, "totalElements": 135, "totalPages": 7 }`.
  * Không phân trang: Kanban CRM (giới hạn 200 thẻ/cột, thẻ cũ nhất bị ẩn kèm nút "Xem tất cả" chuyển sang dạng danh sách), lịch (`calendar` giới hạn bởi khoảng ngày), danh mục nhỏ (gói dịch vụ, nhân sự, kho).

### 1.3. Danh mục mã lỗi
**Mã chung:** `BAD_REQUEST` (400, kèm `errors[]` khi lỗi validation), `UNAUTHORIZED` (401), `FORBIDDEN` (403), `NOT_FOUND` (404), `METHOD_NOT_ALLOWED` (405), `CONFLICT` (409), `CONCURRENT_MODIFICATION` (409 — bản ghi đã bị người khác sửa, tải lại rồi thử lại), `TOO_MANY_REQUESTS` (429 — *(v1.2, chưa làm)* giới hạn tần suất ở gateway/§3; hiện chưa backend nào trả mã này, giới hạn gửi OTP của FN-AUTH-02 không trả lỗi), `INTERNAL_SERVER_ERROR` (500).

**Mã nghiệp vụ phía Admin:**
| Mã | HTTP | Ngữ cảnh |
| :--- | :--- | :--- |
| `INVALID_CREDENTIALS` | 401 | Sai email **hoặc** mật khẩu (không phân biệt để tránh dò email). |
| `ACCOUNT_LOCKED` | 403 | Tài khoản bị vô hiệu hóa. |
| `TOO_MANY_ATTEMPTS` | 429 | Đăng nhập sai quá số lần cho phép (§5A). |
| `INVALID_REFRESH_TOKEN` | 401 | Refresh token sai, hết hạn hoặc đã bị thu hồi. |
| `PASSWORD_CHANGE_REQUIRED` | 403 | Tài khoản dùng mật khẩu tạm, phải đổi trước khi gọi API khác. |
| `WRONG_PASSWORD` | 400 | Mật khẩu hiện tại không đúng khi đổi mật khẩu. |
| `EMAIL_EXISTS` | 409 | Email tài khoản đã tồn tại. |
| `LAST_ADMIN` | 409 | Không thể hạ quyền/khóa quản lý cuối cùng. |
| `CANNOT_MODIFY_SELF` | 409 | Không tự khóa / tự hạ quyền chính mình. |
| `PACKAGE_IN_USE` | 409 | Xóa gói đã dùng trong hợp đồng hoặc lịch hẹn (FN-ADM-PKG-01); gói đó chỉ tắt được. |
| `STUDIO_SUSPENDED` | 403 | Studio của tài khoản đang tạm ngưng hoặc đã quá hạn thuê bao (ADR-0001): đăng nhập và mọi API của studio bị từ chối. |
| `STAFF_ALREADY_LINKED` | 409 | Hồ sơ nhân sự đã gắn với một tài khoản đăng nhập khác (FN-ADM-USER-01). |
| `STAFF_NOT_FOUND` | 400 | Có nhân sự trong `staffIds` không tồn tại. |
| `STAFF_SCHEDULE_CONFLICT` | 409 | Nhân sự trùng lịch (kèm tên). |
| `INVALID_STATUS_TRANSITION` | 409 | Chuyển trạng thái không hợp lệ theo §1.6. |
| `ASSET_CODE_EXISTS` | 409 | Mã trang phục/thiết bị đã tồn tại. |
| `ASSET_NOT_AVAILABLE` | 409 | Trang phục vướng lịch thuê/bảo dưỡng. |
| `LEAD_HAS_CONTRACT` | 409 | Xóa khách hàng đã có hợp đồng. |
| `DEPOSIT_EXCEEDS_TOTAL` | 400 | Tiền cọc lớn hơn tổng giá trị hợp đồng. |
| `CONTRACT_LOCKED` | 409 | Sửa hợp đồng đã `COMPLETED`/`CANCELLED`; đặt lịch hoặc gửi link cho hợp đồng `CANCELLED` *(v1.2.7)*. |
| `REFUND_NOT_CONFIRMED` | 409 | Sửa hợp đồng làm tổng mới thấp hơn số đã trả mà `refundAmount` không đúng phần dư *(v1.2.7)*. |
| `REFUND_EXCEEDS_PAID` | 400 | Hủy hợp đồng với số tiền hoàn lớn hơn số khách đã trả *(v1.2.7)*. |
| `CONTRACT_NOT_PAYABLE` | 409 | Ghi thu vào hợp đồng `CANCELLED`/`COMPLETED`. |
| `PAYMENT_EXCEEDS_REMAINING` | 400 | Số tiền thu vượt công nợ còn lại. |
| `CONTRACT_NOT_PAID` | 409 | Xác nhận bàn giao khi còn công nợ. |
| `TRANSACTION_ALREADY_VOIDED` | 409 | Hủy phiếu thu/chi đã bị hủy. |
| `ZALO_NOT_AVAILABLE` | 400 | SĐT khách chưa đăng ký Zalo. |
| `SHARE_LINK_EXPIRED` | 410 | Link hợp đồng công khai hết hạn hoặc đã bị thu hồi. |
| `ZALO_OA_NOT_CONFIGURED` | 400 | Studio chưa kết nối Zalo OA (FN-ADM-SET-02). |
| `ZALO_OA_AUTH_FAILED` | 502 | Không lấy được access token từ Zalo (App ID/Secret sai, refresh token hết hạn hoặc đã dùng). |
| `ZALO_SEND_FAILED` | 502 | Zalo từ chối hoặc không nhận tin ZNS; thông điệp kèm mã lỗi của Zalo. |

**Mã nghiệp vụ phía Mobile (Phần A)** *(v1.1.2)* — dùng chung `INVALID_CREDENTIALS`, `ACCOUNT_LOCKED`, `EMAIL_EXISTS`, `INVALID_STATUS_TRANSITION` và *(v1.1.4)* `INVALID_REFRESH_TOKEN` (FN-AUTH-07) ở trên:
| Mã | HTTP | Ngữ cảnh |
| :--- | :--- | :--- |
| `INVALID_GOOGLE_TOKEN` | 401 | Google ID token sai/hết hạn, đăng nhập Google chưa được cấu hình, hoặc *(v1.1.3)* email Google chưa được Google xác thực. Đăng nhập Google vào một tài khoản có sẵn nhưng chưa xác thực email → `409 EMAIL_EXISTS` (không gộp tài khoản). Tài khoản được nhận diện theo mã người dùng Google (`sub`, cột `users.google_sub`) nên vẫn đúng khi email Google đổi; lần đầu đăng nhập Google, tài khoản cùng email được gắn với `sub` đó; email đã gắn với một `sub` khác (địa chỉ Gmail bị tái sử dụng) → `409 EMAIL_EXISTS`. |
| `INVALID_OTP` | 400 | Mã OTP sai, hoặc không có mã nào đang chờ cho email này. |
| `OTP_EXPIRED` | 400 | Mã quá 5 phút hoặc đã sai 5 lần — phải gửi lại mã (`POST /auth/send-otp`). |
| `ROLE_ALREADY_SET` | 409 | Tài khoản đã chọn vai trò (FN-AUTH-03 chỉ gọi một lần). |
| `PLAN_ALREADY_EXISTS` | 409 | Cặp đôi đã có kế hoạch `PLANNING` (là chủ hoặc bạn đời đã đồng bộ). |
| `INVALID_SYNC_CODE` | 400 | Mã kết nối không tồn tại, đã dùng, hết hạn hoặc thuộc kế hoạch không còn hoạt động. |
| `CANNOT_JOIN_OWN_PLAN` | 409 | Dùng mã kết nối của chính kế hoạch mình. |
| `PLAN_ALREADY_SYNCED` | 409 | Kế hoạch đã có bạn đời (tạo mã mới hoặc tham gia đều bị chặn). |
| `INVALID_RECIPIENT` | 400 | Người nhận tin nhắn không tồn tại, bị khóa, là chính mình, hoặc không phải cặp Cặp đôi ↔ Vendor. |
| `AI_SERVICE_UNAVAILABLE` | 503 | Dịch vụ AI planner lỗi/quá thời gian hoặc trả về kế hoạch rỗng. |
| `PACKAGE_NOT_QUOTABLE` | 400 | Gửi yêu cầu báo giá cho gói của Studio (chỉ gói của Vendor nhận báo giá — FN-VND-01). |
| `QUOTE_ALREADY_OPEN` | 409 | Cặp đôi đã có yêu cầu báo giá đang mở (`PENDING`/`QUOTED`) cho cùng gói (kèm `data.existingId`). |

### 1.4. Định tuyến API qua Nginx Gateway *(v1.1)*
| Tiền tố | Service | Ghi chú |
| :--- | :--- | :--- |
| `/api/v1/auth/**`, `/api/v1/users/**`, `/api/v1/client/**`, `/api/v1/messages/**`, `/ws/**` | `client-console/backend` | Mobile (Couple/Vendor). |
| `/api/v1/admin/**` (gồm cả `/api/v1/admin/auth/**`) | `admin-console/backend` | Web Admin. Xác thực Admin **không** dùng `/api/v1/auth/**`. |
| `/api/v1/public/**` | `admin-console/backend` | Trang hợp đồng công khai cho khách (§FN-PUB-CONTR-01), không cần đăng nhập, có rate-limit. |
| `/` | `admin-console/frontend` | SPA, gồm route công khai `/c/{token}`. |

### 1.5. Phân quyền Web Admin *(v1.1, viết lại ở v1.2.3 — CR-22)*
**Quản lý** (`ROLE_ADMIN`) luôn có mọi quyền, không tắt bớt được. Mỗi tài khoản `ROLE_STAFF` có **danh sách quyền riêng** (`permissions`) do Quản lý bật/tắt ở FN-ADM-USER-01. "Leader" và "Nhân viên" chỉ là **mẫu** đánh dấu sẵn trên giao diện, không phải vai trò và không được lưu.

Quyền được thực thi ở **2 lớp**: (1) theo URL trong `SecurityFilterChain` — chạy *trước* khi parse/validate body nên người thiếu quyền luôn nhận `403 FORBIDDEN` thay vì `400`; (2) `@PreAuthorize` trên controller (phòng thủ chiều sâu). Quyền đọc từ DB ở mỗi request nên đổi quyền có hiệu lực **ngay ở request tiếp theo**, không cần đăng nhập lại. "Của mình" = bản ghi gắn với `users.staff_member_id` của người gọi.

| Quyền (`Permission`) | Cho phép | Mẫu Leader | Mẫu Nhân viên |
| :--- | :--- | :---: | :---: |
| `DASHBOARD_VIEW` | KPI, biểu đồ doanh thu (FN-ADM-DASH-01/02); không có thì trang Tổng quan chỉ có lịch hôm nay | ✖ | ✖ |
| `PACKAGE_CREATE` | Tạo gói dịch vụ | ✖ | ✖ |
| `PACKAGE_UPDATE` | Sửa gói | ✖ | ✖ |
| `PACKAGE_TOGGLE` | Bật/tắt kinh doanh gói | ✖ | ✖ |
| `PACKAGE_DELETE` | Xóa gói | ✖ | ✖ |
| `CONTRACT_CREATE` | Tạo hợp đồng | ✔ | ✖ |
| `CONTRACT_UPDATE` | Sửa hợp đồng, kể cả gói và tiền *(v1.2.7)* | ✔ | ✖ |
| `CONTRACT_PAYMENT` | Ghi thu cho hợp đồng từ màn chi tiết, không cần quyền sổ quỹ *(v1.2.7)* | ✔ | ✖ |
| `CONTRACT_DELIVER` | Xác nhận bàn giao, thu hồi link | ✔ | ✖ |
| `CONTRACT_CANCEL` | Hủy hợp đồng và hoàn tiền *(v1.2.7)* | ✖ | ✖ |
| `FINANCE_VIEW` | Xem sổ quỹ, tổng hợp | ✖ | ✖ |
| `FINANCE_CREATE` | Ghi phiếu thu, chi (kể cả thu cho hợp đồng) | ✖ | ✖ |
| `BOOKING_VIEW_ALL` | Xem lịch toàn studio; không có thì chỉ thấy lịch được phân công cho mình hoặc do mình tạo | ✔ | ✖ |
| `BOOKING_CREATE` | Tạo lịch hẹn | ✔ | ✔ |
| `BOOKING_APPROVE` | Duyệt, từ chối lịch đang chờ (FN-ADM-CAL-05) và đổi trạng thái lịch của bất kỳ ai; không có thì chỉ đổi lịch của mình đã được duyệt (FN-ADM-CAL-04) | ✔ | ✖ |
| `ASSET_CREATE` | Nhập món mới vào kho, đánh dấu hỏng/đã sửa *(v1.2.9)* | ✔ | ✖ |
| `ASSET_RESERVE` | Giữ lịch đồ, giao và nhận trả *(v1.2.9)*; không có `ASSET_APPROVE` thì phải chờ duyệt | ✔ | ✔ |
| `ASSET_APPROVE` | Duyệt, từ chối, hủy giữ lịch đồ của bất kỳ ai *(v1.2.9)* | ✔ | ✖ |
| `STAFF_CREATE` | Thêm hồ sơ nhân sự | ✖ | ✖ |
| `TASK_MANAGE` | Xem, giao, đánh dấu, xóa công việc của nhân sự | ✔ | ✖ |
| `CUSTOMER_MANAGE` | CRM: tạo khách, chuyển giai đoạn, sửa thông tin khách, ghi chú liên hệ *(v1.2.11)* | ✔ | ✔ |
| `CUSTOMER_ASSIGN` | Đổi người phụ trách khách, giao khách cho người khác *(v1.2.11)* | ✔ | ✖ |
| `SUPPLIER_MANAGE` | Thêm, sửa, xóa nhà cung cấp trong danh bạ (FN-ADM-SUP-01) *(v1.2.12)* | ✔ | ✖ |

* **Mọi tài khoản studio:** xem gói dịch vụ, kho, danh sách nhân sự, CRM; hợp đồng (xem danh sách và chi tiết kèm phiếu thu, xem trước, tải PDF, chia sẻ Zalo); thông báo, tìm kiếm; xem cài đặt studio; đổi mật khẩu của mình.
* **Chỉ Quản lý, không trao được:** quản lý tài khoản và quyền (FN-ADM-USER-01), sửa cài đặt studio (FN-ADM-SET-01), Zalo OA (FN-ADM-SET-02). Ai trao được quyền thì có thể tự cấp cho mình mọi quyền.
* **Cách đọc Phần B:** endpoint ghi `ROLE_ADMIN` nghĩa là Quản lý **hoặc** tài khoản có quyền tương ứng trong bảng trên; chỗ ghi `ROLE_STAFF` "chỉ của mình" áp dụng cho tài khoản không có quyền đó.
* **Chức năng chưa làm** (sửa/hủy lịch, hủy phiếu, sửa kho, sửa nhân sự, xóa khách, nhật ký): quyền được thêm vào bảng cùng lúc với chức năng, mặc định **tắt** với tài khoản đã có; trước đó chỉ Quản lý.
* **Bảng `user_permissions`** (V22): `user_id` (FK `users`, `ON DELETE CASCADE`), `permission` (VARCHAR 40), khóa chính (`user_id`, `permission`). Migration cấp mẫu Nhân viên cho mọi tài khoản `ROLE_STAFF` đã có.

*(v1.2.0)* Mọi quyền trên chỉ trong **studio của người gọi** (ADR-0001). Vai trò thứ ba `ROLE_PLATFORM_ADMIN` (chủ nền tảng) chỉ dùng Module 5B `/api/v1/platform/**` (tạo, tạm ngưng/gia hạn studio, thêm quản lý) cùng `auth/me`, đổi mật khẩu, đăng xuất; không đọc được dữ liệu của studio nào.

### 1.6. Vòng đời trạng thái (State Machines) *(v1.1)*
Mọi chuyển trạng thái ngoài các mũi tên dưới đây trả `409 INVALID_STATUS_TRANSITION`.

**Hợp đồng — `ContractStatus`: `DRAFT | DEPOSITED | IN_PROGRESS | COMPLETED | CANCELLED`**
```mermaid
stateDiagram-v2
    [*] --> DRAFT: Tạo hợp đồng (chưa thu tiền)
    DRAFT --> DEPOSITED: Thu khoản đầu tiên (paid_amount > 0)
    DEPOSITED --> IN_PROGRESS: Đến ngày sự kiện đầu tiên / lịch đầu tiên chuyển IN_PROGRESS / nhận cọc khi đã có lịch bắt đầu
    IN_PROGRESS --> COMPLETED: remaining_amount = 0 VÀ đã xác nhận bàn giao
    DEPOSITED --> COMPLETED: remaining_amount = 0 VÀ đã xác nhận bàn giao (hợp đồng không có lịch hẹn, vd. chỉ thuê váy)
    DRAFT --> CANCELLED
    DEPOSITED --> CANCELLED
    IN_PROGRESS --> CANCELLED
```
* **`PAID_FULL` không phải trạng thái hợp đồng** (bản 1.0 dùng lẫn). Tình trạng thanh toán là thuộc tính dẫn xuất `paymentStatus`: `UNPAID` (paid = 0) | `PARTIAL` | `PAID_FULL` (remaining = 0) | `OVERDUE` (có đợt quá hạn chưa trả đủ — ưu tiên hiển thị hơn `PARTIAL`).
* Trả đủ tiền **không** tự hoàn tất hợp đồng *(v1.1 — bản hiện tại tự chuyển `COMPLETED` khi trả đủ)*: khách có thể trả 100% trước ngày chụp. `COMPLETED` chỉ đạt được khi trả đủ **và** quản lý xác nhận bàn giao (`POST /contracts/{id}/deliver`); nếu đã bàn giao trước rồi mới trả nốt, phiếu thu cuối tự chuyển `COMPLETED`.
* Hợp đồng `IN_PROGRESS` được tính là "đang chạy" trên Dashboard cùng với `DEPOSITED`.

**Lịch hẹn — `BookingStatus`: `UPCOMING | CONFIRMED | IN_PROGRESS | COMPLETED | CANCELLED`**
* `UPCOMING → CONFIRMED` (khách đã xác nhận) `→ IN_PROGRESS` (đang chụp/thử) `→ COMPLETED`. Cho phép nhảy `UPCOMING → IN_PROGRESS`.
* Mọi trạng thái trừ `COMPLETED` → `CANCELLED`. Lịch `CANCELLED`/`COMPLETED` không sửa được.

**Khách hàng CRM — `LeadStage`: `NEW_LEAD | IN_CONSULTATION | AWAITING_DEPOSIT | IN_PROGRESS | COMPLETED | LOST`**
* Kéo thả tự do giữa 3 cột đầu. `IN_PROGRESS`/`COMPLETED` do hệ thống đồng bộ từ hợp đồng (§FN-ADM-CRM-03); kéo tay vào 2 cột này chỉ được phép khi khách đã có hợp đồng.
* `LOST` *(v1.1, làm ở v1.2.7)*: khách không chốt / hợp đồng bị hủy — mặc định không hiện trên Kanban; bật bộ lọc "Hiện khách đã mất" thì có thêm cột "Đã mất", kéo vào để đánh dấu và kéo ra để chăm lại. Khách `LOST` có hợp đồng mới nhận cọc → `IN_PROGRESS`.

**Giữ lịch trang phục — `ReservationStatus`: `PENDING | CONFIRMED | PICKED_UP | RETURNED | CANCELLED`** *(v1.2.9)*
* `PENDING → CONFIRMED` (duyệt) `→ PICKED_UP` (khách nhận đồ) `→ RETURNED` (khách trả). `PENDING`/`CONFIRMED → CANCELLED`.
* Mọi trạng thái trừ `CANCELLED` đều chiếm lịch khi kiểm tra trùng; `PICKED_UP` quá ngày trả còn chiếm tới `hôm nay + maintenance_buffer_days`.

**Đợt thanh toán — `InstallmentStatus`: `PENDING | PARTIAL | PAID | OVERDUE | CANCELLED`** (xem §FN-ADM-FIN-02).

**Yêu cầu báo giá — `QuoteRequestStatus`: `PENDING | QUOTED | ACCEPTED | DECLINED | CANCELLED`** *(v1.1.3, FN-VND-03)*
* `PENDING → QUOTED` (Vendor báo giá; `QUOTED → QUOTED` khi báo lại giá) `→ ACCEPTED` (Cặp đôi chấp nhận, sinh Vendor Project).
* `PENDING`/`QUOTED → DECLINED` (Vendor từ chối) hoặc `→ CANCELLED` (Cặp đôi hủy). `ACCEPTED`/`DECLINED`/`CANCELLED` là trạng thái cuối.

**Dự án Vendor — `VendorProjectStatus`: `UPCOMING | IN_PROGRESS | COMPLETED | CANCELLED`** *(v1.1.3, FN-VND-04)*
* `UPCOMING → IN_PROGRESS → COMPLETED`; cho phép nhảy `UPCOMING → COMPLETED`. `UPCOMING`/`IN_PROGRESS → CANCELLED` do Vendor hủy, hoặc khi Vendor duyệt yêu cầu hủy của Cặp đôi (yêu cầu hủy không phải trạng thái riêng: `cancel_requested_at` khác null). `COMPLETED`/`CANCELLED` không sửa được.

---

## PHẦN A: CLIENT & MOBILE APP FUNCTIONS (CẶP ĐÔI & FREELANCER)

### MODULE 1: AUTHENTICATION & ONBOARDING

#### `FN-AUTH-01: Đăng nhập bằng Email & Mật khẩu`
* **Mục tiêu:** Xác thực danh tính người dùng bằng email và mật khẩu.
* **Endpoint:** `POST /api/v1/auth/login`
* **Quyền truy cập:** Public
* **Input Schema:**
  ```json
  {
    "email": "ngoc.hoang@example.com",
    "password": "Password123@"
  }
  ```
* **Validation Rules:**
  * `email`: Bắt buộc, định dạng email chuẩn RFC 5322.
  * `password`: Bắt buộc, tối thiểu 6 ký tự.
* **Quy trình xử lý (Business Logic):**
  1. Tìm `email` trong bảng `users` (không phân biệt hoa thường). Nếu không có **hoặc** BCrypt kiểm tra mật khẩu không khớp -> trả về `401 INVALID_CREDENTIALS` với cùng một thông điệp *(v1.1 — bỏ `404 USER_NOT_FOUND` để không lộ email đã đăng ký)*.
  2. Kiểm tra trường `is_active`. Nếu `false` -> trả về `403 ACCOUNT_LOCKED`.
  3. Nếu tài khoản chưa xác thực OTP (`is_verified == false`), hệ thống sinh mã OTP mới và yêu cầu xác thực.
  4. Sinh cặp JWT Token (`accessToken` hạn 2 giờ, `refreshToken` hạn 30 ngày). *(v1.1.4)* Làm mới và thu hồi: FN-AUTH-07.
* **Output Schema (200 OK):**
  ```json
  {
    "success": true,
    "data": {
      "accessToken": "eyJhbGciOi...",
      "refreshToken": "eyJhbGciOi...",
      "user": {
        "id": "c1f2e3d4-...",
        "email": "ngoc.hoang@example.com",
        "fullName": "Ngọc & Hoàng",
        "phone": "0912345678",
        "avatarUrl": null,
        "role": "ROLE_COUPLE",
        "hasPlan": true,
        "isVerified": true,
        "pendingEmail": null
      }
    }
  }
  ```
  * *(v1.1.4)* Đối tượng `user` (dùng chung cho FN-AUTH-01..06): `phone`, `avatarUrl` có thể `null`; `role` `null` khi chưa chọn vai trò (FN-AUTH-03); `pendingEmail` là email đang chờ xác nhận (FN-AUTH-04), `null` khi không có.

#### `FN-AUTH-02: Xác thực mã OTP`
* **Mục tiêu:** Xác minh email đăng ký thông qua mã số 4 chữ số.
* **Endpoint:** `POST /api/v1/auth/verify-otp`
* **Input Schema:**
  ```json
  {
    "email": "ngoc.hoang@example.com",
    "otpCode": "8421"
  }
  ```
* **Validation & Business Rules:**
  * `otpCode`: Chuỗi đúng 4 ký tự số (`^[0-9]{4}$`).
  * Mã OTP có hiệu lực trong 5 phút tính từ thời điểm tạo.
  * Nhập sai quá 5 lần liên tiếp sẽ vô hiệu hóa mã OTP và bắt gửi lại.
  * Nếu thành công: Cập nhật `is_verified = true` trong cơ sở dữ liệu.
  * *(v1.1.2)* Sai mã → `400 INVALID_OTP`; sau 5 lần sai hoặc quá 5 phút → `400 OTP_EXPIRED`. Mã chỉ dùng một lần và chỉ lưu dạng băm. Mã mới (đăng nhập tài khoản chưa xác thực, đổi email, hoặc gửi lại) thay thế mã cũ.
  * *(v1.1.2)* Gửi lại mã: `POST /api/v1/auth/send-otp` `{ "email" }` — luôn trả `200` (không tiết lộ email có tồn tại); chỉ gửi khi tài khoản tồn tại, đang hoạt động và chưa xác thực *(v1.1.3 — hoặc đang đổi sang email này, FN-AUTH-04)*.
  * *(v1.1.3)* **Giới hạn gửi mã:** tối đa 5 mã mỗi tài khoản mỗi giờ (tính cả mã gửi khi đăng nhập/đổi email). Vượt quá thì không gửi mã mới, mã cũ vẫn dùng được, `send-otp` vẫn trả `200`. Lý do: mỗi mã mới đặt lại số lần sai, nên không giới hạn thì "gửi lại + đoán 5 lần" sẽ dò ra mã 4 số; với giới hạn này là tối đa 25 lần đoán mỗi giờ.
  * *(v1.1.3)* Mỗi mã chỉ xác thực **đúng địa chỉ email đã nhận mã** (`email` trong body phải là địa chỉ đó).
  * *(v1.1.2)* Tài khoản Studio (`ROLE_ADMIN`/`ROLE_STAFF`) không đăng nhập được app mobile (`401 INVALID_CREDENTIALS`), và ngược lại tài khoản mobile không đăng nhập được Web Admin.

#### `FN-AUTH-03: Lựa chọn vai trò (Role Picker Onboarding)`
* **Mục tiêu:** Gán vai trò ban đầu cho người dùng sau khi đăng ký tài khoản mới.
* **Endpoint:** `PUT /api/v1/users/role`
* **Input Schema:**
  ```json
  {
    "role": "ROLE_COUPLE" // hoặc "ROLE_VENDOR"
  }
  ```
* **Business Logic:**
  * Chỉ chấp nhận `ROLE_COUPLE` hoặc `ROLE_VENDOR` (vai trò `ROLE_STAFF`/`ROLE_ADMIN` chỉ được cấp qua §FN-ADM-USER-01).
  * Nếu chọn `ROLE_COUPLE`: Tạo bản ghi mặc định trong `wedding_plans` ở trạng thái nháp (`hasPlan = false`).
  * Nếu chọn `ROLE_VENDOR`: Tạo hồ sơ Vendor mặc định trong `vendor_profiles`.
  * *(v1.1.2)* Tài khoản mới (vd. tạo qua Google) có `role = null` cho tới khi chọn; trong thời gian đó chỉ gọi được `/auth/me`, `/users/**` và hộp thư thông báo (`403` với các API khác). Vai trò chỉ chọn **một lần**: gọi lại → `409 ROLE_ALREADY_SET`. Giá trị khác `ROLE_COUPLE`/`ROLE_VENDOR` → `400`.
  * *(v1.1.2)* Kế hoạch `DRAFT` tạo ở bước này **không** tính là "có kế hoạch" (`hasPlan = false`, FN-PLAN-02 không trả `data`); FN-PLAN-01/03 sẽ dùng lại bản ghi này.
* **Output (200):** đối tượng `user` như FN-AUTH-01.

#### `FN-AUTH-04: Cập nhật hồ sơ cá nhân`
* **Endpoint:** `PUT /api/v1/users/me` — người dùng đã đăng nhập.
* **Input:** `{ "fullName": "Ngọc & Hoàng", "email": "ngoc.hoang@example.com", "phone": "0912345678" }`.
* **Validation:** `fullName` 1–100 ký tự; `email` RFC 5322, trùng email người khác → `409 EMAIL_EXISTS`; `phone` rỗng hoặc đúng §1.1.
* *(v1.1.3)* **Đổi email:** email mới **không** thay email cũ ngay — được lưu vào `pending_email` và gửi OTP tới địa chỉ mới (FN-AUTH-02). `email` và `is_verified` giữ nguyên cho tới khi OTP của địa chỉ mới được xác nhận (`POST /auth/verify-otp` với `email` = địa chỉ mới), lúc đó email mới thay email cũ. Nếu trong lúc chờ đã có tài khoản khác dùng địa chỉ đó → xác nhận trả `409 EMAIL_EXISTS` và yêu cầu đổi bị hủy. Gửi lại email hiện tại → hủy yêu cầu đổi đang chờ. Lý do: nếu email chưa xác thực được ghi ngay, một người có thể "chiếm chỗ" email của người khác, và chủ thật khi đăng nhập Google sẽ vào nhầm tài khoản của họ.
* **Output (200):** đối tượng `user` như FN-AUTH-01, *(v1.1.3)* thêm `pendingEmail` (null khi không có yêu cầu đổi).

#### `FN-AUTH-05: Đăng nhập bằng Google` ✅ *(v1.1.4 — đặc tả hóa)*
* **Endpoint:** `POST /api/v1/auth/google` — Public.
* **Input:** `{ "idToken": "eyJhbGciOi..." }` — ID token do Google Sign-In cấp cho app (bắt buộc). Audience phải là một client ID trong cấu hình `app.google.client-ids` (Web client của dự án).
* **Business Logic:**
  1. Xác minh chữ ký, hạn, issuer, audience của ID token. Sai/hết hạn, hoặc server chưa cấu hình Google → `401 INVALID_GOOGLE_TOKEN`.
  2. Email Google chưa được Google xác thực (`email_verified = false`) → `401 INVALID_GOOGLE_TOKEN`.
  3. Tìm tài khoản theo mã người dùng Google (`sub` → `users.google_sub`). Không có thì tìm theo email (không phân biệt hoa thường) để **gắn** tài khoản một lần:
     * Tài khoản mobile có email đó nhưng **chưa xác thực**, hoặc đã gắn với một `sub` khác (địa chỉ Gmail bị tái sử dụng) → `409 EMAIL_EXISTS` (không gộp tài khoản).
     * Tài khoản Studio (`ROLE_ADMIN`/`ROLE_STAFF`) → `401 INVALID_CREDENTIALS`.
  4. Không có tài khoản nào → tạo mới: `email` (chữ thường), `fullName` = tên Google (thiếu thì lấy phần trước `@`), mật khẩu ngẫu nhiên không dùng được để đăng nhập email, `role = null` (chọn ở FN-AUTH-03).
  5. Lưu `google_sub`, `is_verified = true`; `avatar_url` lấy ảnh Google nếu đang trống.
  6. `is_active = false` → `403 ACCOUNT_LOCKED`. Thành công cấp token như FN-AUTH-01 bước 4.
* **Output (200):** như FN-AUTH-01 `{ accessToken, refreshToken, user }`.

#### `FN-AUTH-06: Người dùng hiện tại` ✅ *(v1.1.4 — đặc tả hóa)*
* **Endpoint:** `GET /api/v1/auth/me` — mọi người dùng đã đăng nhập (kể cả chưa chọn vai trò).
* **Output (200):** đối tượng `user` như FN-AUTH-01. App gọi khi khởi động để khôi phục phiên. Token sai/hết hạn, hoặc tài khoản đã bị khóa/xóa (người dùng được đọc lại từ DB mỗi request) → `401 UNAUTHORIZED`.

#### `FN-AUTH-07: Làm mới phiên & Đăng xuất trên mobile` ✅ *(v1.1.4)*
* **Mục tiêu:** Người dùng app giữ phiên đăng nhập tới 30 ngày mà không phải đăng nhập lại mỗi 2 giờ; token bị lộ có thể bị thu hồi.
* **Lưu trữ:** bảng `refresh_tokens` (migration mới): `id` (UUID = claim `jti` của refresh token), `user_id` (FK `users`, `ON DELETE CASCADE`), `expires_at`, `used_at` (nullable), `revoked_at` (nullable), `created_at`. Không lưu chuỗi token. Mỗi lần cấp token (FN-AUTH-01, FN-AUTH-05, làm mới) tạo một dòng; refresh token mang thêm claim `jti`.
* **Làm mới:** `POST /api/v1/auth/refresh` — Public. Input: `{ "refreshToken": "..." }` (bắt buộc).
  1. Kiểm tra chữ ký, hạn, issuer của dịch vụ mobile và `typ = refresh`; access token hoặc token của Web Admin bị từ chối.
  2. Khóa dòng `refresh_tokens` theo `jti` (`SELECT … FOR UPDATE`). Không có dòng, đã thu hồi hoặc hết hạn → `401 INVALID_REFRESH_TOKEN`.
  3. **Phát hiện dùng lại:** `used_at` đã có giá trị (token đã được đổi trước đó — dấu hiệu bị đánh cắp) → thu hồi **mọi** refresh token còn hiệu lực của user, trả `401 INVALID_REFRESH_TOKEN`.
  4. User không còn hoạt động (`is_active = false`) → `403 ACCOUNT_LOCKED`; tài khoản Studio → `401 INVALID_REFRESH_TOKEN`.
  5. Thành công (xoay vòng): đánh dấu `used_at = now()` cho dòng cũ, cấp **cặp token mới** (refresh token mới hạn 30 ngày tính từ lúc làm mới).
* **Output (200):** `{ "accessToken": "...", "refreshToken": "...", "user": { … } }` như FN-AUTH-01.
* **Đăng xuất:** `POST /api/v1/auth/logout` — Public. Input `{ "refreshToken": "..." }`. Thu hồi đúng token đó (`revoked_at`); token sai/đã thu hồi vẫn trả `200` (idempotent, không tiết lộ gì).
* **Đăng xuất mọi thiết bị:** `POST /api/v1/auth/logout-all` — người dùng đã đăng nhập; thu hồi mọi refresh token của mình. Trả `200`.
* **Quy tắc khác:**
  * Khóa tài khoản có hiệu lực ngay với access token (vai trò và `is_active` được đọc từ DB mỗi request, §client backend) và với làm mới (bước 4).
  * Xác nhận đổi email (FN-AUTH-04) **không** thu hồi phiên. Khi có chức năng đổi mật khẩu trên mobile, đổi mật khẩu thu hồi các refresh token khác.
  * Dọn dẹp: job hằng ngày xóa các dòng `expires_at < now() - 7 ngày`.
* **App mobile:**
  * Lưu cặp token trong `flutter_secure_storage` (Keychain/Keystore); khởi động app → nếu có token thì gọi FN-AUTH-06 để khôi phục phiên.
  * Gặp `401` từ API (trừ chính `/auth/refresh`) → làm mới **một lần** rồi gửi lại request. Chỉ một request làm mới tại một thời điểm (single-flight); các request khác chờ kết quả. Bắt buộc single-flight vì gửi cùng một refresh token hai lần sẽ bị coi là dùng lại (bước 3) và thu hồi mọi phiên.
  * Làm mới bị **từ chối** (`401`/`403`) → xóa token, đăng xuất Google (nếu có), về màn hình đăng nhập. Không có phản hồi (mất mạng) hoặc lỗi server (`5xx`, ví dụ `502` khi đang deploy) → **giữ** phiên, request ban đầu báo lỗi; lần sau thử lại. Khôi phục phiên lúc mở app theo cùng quy tắc. Nút Đăng xuất gọi `/auth/logout` rồi xóa token.

---

### MODULE 2: QUẢN LÝ KẾ HOẠCH CƯỚI CẶP ĐÔI (COUPLE WEDDING PLAN)

#### `FN-PLAN-01: Tạo Kế hoạch Cưới thủ công (Create Plan)`
* **Mục tiêu:** Thiết lập ngân sách ban đầu và phân bổ danh mục chi phí cho đám cưới.
* **Endpoint:** `POST /api/v1/client/plans`
* **Quyền truy cập:** `ROLE_COUPLE`
* **Input Schema:**
  ```json
  {
    "weddingDate": "2026-10-20",
    "engagementDate": "2026-10-15",
    "totalBudget": 300000000,
    "categories": [
      { "name": "Nhà hàng & Tiệc", "allocatedAmount": 150000000 },
      { "name": "Chụp ảnh & Quay phim", "allocatedAmount": 30000000 }
    ]
  }
  ```
* **Validation Rules:**
  * `totalBudget`: Số nguyên dương, tối thiểu 10.000.000 VND.
  * `weddingDate`: Định dạng ngày chuẩn, phải sau ngày hiện tại ít nhất 7 ngày.
  * `categories`: Mảng có ít nhất 1 phần tử. Tổng `allocatedAmount` của các danh mục không được vượt quá `totalBudget` * 1.5 (cho phép dự trù phụ trội tối đa 50%).
  * *(v1.1.4)* `categories` tối đa 30 phần tử; `name` bắt buộc, 1–100 ký tự; `allocatedAmount` bắt buộc, ≥ 0. `engagementDate` tùy chọn. Vượt tổng 150% → `400` trên trường `categories`.
* **Business Logic:**
  1. Kiểm tra xem cặp đôi đã có kế hoạch nào đang hoạt động (`status = PLANNING`) chưa. Nếu có -> trả về `409 PLAN_ALREADY_EXISTS`.
  2. Tạo bản ghi `WeddingPlan`.
  3. Lặp qua danh sách `categories`, tạo tương ứng các bản ghi `BudgetItem` với `status = PLANNED`, `actualAmount = 0`.
  4. Tự động sinh danh sách công việc chuẩn (Default Checklist tasks) theo mốc thời gian:
     * Trước 6 tháng: Khảo sát địa điểm, Chọn concept.
     * Trước 3 tháng: Chụp ảnh Pre-wedding, Đặt váy cưới.
     * Trước 1 tháng: Chốt danh sách khách mời, In thiệp cưới.
  5. Cập nhật `users.has_plan = true`.

#### `FN-PLAN-02: Lấy chi tiết Kế hoạch cưới (Get Plan Overview)`
* **Mục tiêu:** Cung cấp dữ liệu cho màn hình Dashboard và màn hình Kế hoạch.
* **Endpoint:** `GET /api/v1/client/plans/my-plan`
* **Output Schema (200 OK):**
  ```json
  {
    "success": true,
    "data": {
      "planId": "3fa85f64-...",
      "weddingDate": "2026-10-20",
      "engagementDate": "2026-10-15",
      "daysRemaining": 120,
      "totalBudget": 300000000,
      "totalSpent": 135000000,
      "spentPercentage": 45.0,
      "tasksProgress": {
        "totalTasks": 12,
        "completedTasks": 5,
        "progressPercentage": 41.7
      },
      "partner": {
        "id": "e2d1c0b9-...",
        "name": "Hoàng",
        "avatarUrl": "https://..."
      },
      "budgetItems": [
        { "id": "uuid", "categoryName": "Nhà hàng & Tiệc", "estimatedAmount": 150000000, "actualAmount": 50000000, "status": "DEPOSITED", "notes": null }
      ],
      "tasks": [
        { "id": "uuid", "title": "Khảo sát địa điểm", "dueDate": "2026-04-20", "monthGroup": "Trước 6 tháng", "isCompleted": true }
      ]
    }
  }
  ```
  * Chưa có kế hoạch → `200` **không có trường `data`** (*(v1.1.4)* xem §1.2 — tương đương `data: null`); app chuyển sang màn hình tạo kế hoạch.
  * `budgetItems`, `tasks` được app dùng trực tiếp cho tab *Ngân sách* và *Công việc* (không gọi API riêng).
* **Công thức tính toán:**
  * `daysRemaining = max(0, weddingDate - CurrentDate)`.
  * `totalSpent = SUM(actualAmount)` của toàn bộ `budget_items`.
  * `spentPercentage = (totalSpent / totalBudget) * 100`, làm tròn 1 chữ số thập phân.
  * `progressPercentage = completedTasks / totalTasks * 100`, làm tròn `HALF_UP` 1 chữ số thập phân *(v1.1.2 — ví dụ cũ ghi 41.6)*; bằng `0` khi `totalTasks = 0`. `spentPercentage` bằng `0` khi `totalBudget = 0`.
  * `partner` là **người còn lại** của cặp đôi so với người gọi (chủ kế hoạch thấy bạn đời và ngược lại); `null` khi chưa đồng bộ.

#### `FN-PLAN-03: Trợ lý AI sinh kế hoạch tự động (In-House AI Wedding Planner)`
* **Mục tiêu:** Sử dụng Custom In-House AI Model (Mô hình chuyên biệt được dự án tự huấn luyện riêng cho lĩnh vực cưới hỏi) để phân tích yêu cầu của cặp đôi và tự động sinh bản phân bổ chi phí & lộ trình công việc.
* **Endpoint:** `POST /api/v1/client/plans/ai-generate`
* **Input Schema:**
  ```json
  {
    "prompt": "Ngân sách của chúng mình là 250 triệu, muốn cưới phong cách thanh lịch tại TP.HCM vào tháng 11/2026, mời khoảng 200 khách.",
    "totalBudget": 250000000,
    "weddingDate": "2026-11-15",
    "guestCount": 200,
    "style": "ELEGANT"
  }
  ```
* **Cơ chế hoạt động với Custom AI Planner Service (`ai-planner-service:8000`):**
  * Backend `client-console/backend` chuyển tiếp request qua REST API nội bộ: `POST http://ai-planner-service:8000/api/v1/predict/wedding-plan`.
  * AI Service chạy Pipeline suy luận dựa trên mô hình tự huấn luyện (Custom Trained Model qua PyTorch / ONNX Runtime).
  * Chuẩn hóa đầu ra theo Structured JSON Schema:
    ```json
    {
      "totalBudget": 250000000,
      "categories": [
        { "name": "Nhà hàng & Tiệc", "amount": 125000000, "notes": "50% tổng ngân sách cho 200 khách" },
        { "name": "Chụp ảnh & Quay phim", "amount": 35000000, "notes": "Gói Pre-wedding & Phóng sự cưới" },
        { "name": "Trang phục & Makeup", "amount": 25000000, "notes": "2 váy cưới, 2 vest, makeup ngày cưới" },
        { "name": "Trang trí tiệc (Decor)", "amount": 35000000, "notes": "Hoa tươi backdrop & bàn gallery" },
        { "name": "Thiệp cưới & Dự phòng", "amount": 30000000, "notes": "Thiệp cưới và 10% chi phí phát sinh" }
      ],
      "tasks": [
        { "title": "Khảo sát và đặt cọc sảnh tiệc", "monthGroup": "Trước 6 tháng", "dueMonthOffset": 6 },
        { "title": "Chọn studio và chụp ảnh Pre-wedding", "monthGroup": "Trước 4 tháng", "dueMonthOffset": 4 },
        { "title": "Thử váy cưới và chọn vest chú rể", "monthGroup": "Trước 2 tháng", "dueMonthOffset": 2 },
        { "title": "Chốt danh sách khách mời và gửi thiệp", "monthGroup": "Trước 1 tháng", "dueMonthOffset": 1 },
        { "title": "Tổng duyệt kịch bản tiệc và xác nhận nhà xe", "monthGroup": "Trước 1 tuần", "dueMonthOffset": 0 }
      ]
    }
    ```
* **Post-processing:** Lưu kết quả trực tiếp vào cơ sở dữ liệu `wedding_plans`, `budget_items`, `plan_tasks` của người dùng trong một Database Transaction duy nhất.
* *(v1.1.2)* **Quy tắc bổ sung:** `prompt` bắt buộc (≤ 2000 ký tự); `totalBudget` nếu có ≥ 10.000.000; `weddingDate` nếu có phải sau hôm nay ≥ 7 ngày, nếu không gửi thì mặc định **hôm nay + 6 tháng**; `guestCount` 1–5000; `style` ∈ `MODERN|CLASSIC|MINIMAL|ELEGANT`. Đã có kế hoạch → `409 PLAN_ALREADY_EXISTS`. `dueDate = weddingDate − dueMonthOffset tháng`, riêng `dueMonthOffset = 0` → `weddingDate − 7 ngày`. `categories[].notes` lưu vào `budget_items.notes`. Gọi AI ngoài transaction; lỗi/timeout/kế hoạch rỗng → `503 AI_SERVICE_UNAVAILABLE`. Thành công tạo thông báo `kind = ai` "Kế hoạch đã sẵn sàng". Trả `201` với schema FN-PLAN-02.

#### `FN-PLAN-04: Đồng bộ Kế hoạch Bạn đời (Couple Sync)`
* **Mục tiêu:** Cho phép 2 tài khoản Cô dâu và Chú rể xem và quản lý chung một Wedding Plan.
* **Endpoints:**
  * `POST /api/v1/client/plans/sync-code`: Tạo mã kết nối gồm 6 ký tự ngẫu nhiên (chỉ chứa chữ in hoa và số, loại bỏ ký tự dễ nhầm lẫn như O, 0, I, 1). Thời hạn mã: 24 giờ.
  * `POST /api/v1/client/plans/join-sync`:
    * Input: `{ "syncCode": "8A9B2C" }`
    * Logic:
      1. Tìm mã trong bảng `plan_sync_codes`, kiểm tra `expires_at > now()` và `is_used == false`.
      2. Gán `partner_id` của bản ghi `wedding_plans` tương ứng.
      3. Đánh dấu `is_used = true`.
      4. Gửi thông báo Push Notification (Firebase Cloud Messaging) cho cả 2 thiết bị: *"Bạn và nửa kia đã kết nối thành công!"*.
  * *(v1.1.2)* `sync-code`: cần kế hoạch `PLANNING` (không có → `404`); kế hoạch đã có bạn đời → `409 PLAN_ALREADY_SYNCED`; mã mới thay thế các mã chưa dùng của kế hoạch. Trả `201 { "syncCode", "expiresAt" }`.
  * *(v1.1.2)* `join-sync`: mã không phân biệt hoa thường, đúng 6 ký tự (sai định dạng → `400` lỗi trường). Lỗi: mã không hợp lệ/đã dùng/hết hạn → `400 INVALID_SYNC_CODE`; mã của chính mình → `409 CANNOT_JOIN_OWN_PLAN`; kế hoạch đã có bạn đời → `409 PLAN_ALREADY_SYNCED`; người tham gia đã có kế hoạch `PLANNING` → `409 PLAN_ALREADY_EXISTS` (kế hoạch `DRAFT` của họ bị xóa). Khóa dòng mã khi đổi để 2 người không cùng dùng một mã. Trả `200` với kế hoạch chung (schema FN-PLAN-02); thông báo `kind = sync` được lưu vào hộp thư của cả hai.

#### `FN-PLAN-05: Đánh dấu hoàn thành công việc (Checklist)`
* **Endpoint:** `PATCH /api/v1/client/plans/tasks/{taskId}` — `ROLE_COUPLE` (chủ kế hoạch hoặc bạn đời đã đồng bộ).
* **Input:** `{ "isCompleted": true }`.
* **Logic:** Task không thuộc kế hoạch của người gọi → `404 NOT_FOUND`. Cập nhật `plan_tasks.is_completed` và `wedding_plans.completed_percentage`; đẩy sự kiện đồng bộ tới thiết bị của bạn đời (FN-PLAN-04).
* *(v1.1.5)* **Đồng bộ:** sau khi lưu (after commit), gửi **data message** FCM (FN-NOTI-02) tới mọi thiết bị của **người còn lại** trong cặp đôi (không gửi cho người vừa tick): `data = { "type": "plan_updated", "planId": "<uuid>" }`, không có tiêu đề/nội dung hiển thị và **không** lưu vào hộp thư. App đang mở màn hình kế hoạch → tải lại FN-PLAN-02. Ngoài ra app luôn tải lại kế hoạch khi quay lại foreground (phòng trường hợp lỡ tin: data message không đảm bảo tới khi app bị hệ điều hành dừng).
* **Output (200):** task đã cập nhật (schema như phần tử `tasks[]` của FN-PLAN-02).

---

### MODULE 3: QUẢN LÝ KHÁCH MỜI (GUEST LIST & RSVP)

#### `FN-GUEST-01: Lấy danh sách và Thống kê khách mời`
* **Endpoint:** `GET /api/v1/client/guests?status={all|attending|pending|declined}&group={groupName}&search={name}`
* **Quy tắc lọc dữ liệu:**
  * Không truyền `status` hoặc `status=all`: Trả về toàn bộ.
  * Lọc theo trạng thái: `attending` (Xác nhận tham gia), `pending` (Chờ phản hồi), `declined` (Từ chối).
  * Tìm kiếm không phân biệt chữ hoa thường (Case-insensitive) theo tên khách mời: `LOWER(name) LIKE LOWER('%keyword%')` (escape ký tự `%`, `_` người dùng nhập).
  * *(v1.1.4)* `status` không phân biệt hoa thường; giá trị khác `all|attending|pending|declined` → `400` trên trường `status`. `group` lọc theo **đúng tên nhóm**. Tham số rỗng = không lọc. `stats` luôn tính trên toàn bộ danh sách, bộ lọc chỉ áp dụng cho `guests`; mới thêm trước.
  * *(v1.1.4)* Chưa có kế hoạch → `200` với `stats` bằng 0 và `guests` rỗng. Mỗi phần tử có thêm `notes` (null khi không có); `phone`, `group`, `tableNumber` có thể null.
* **Output Schema (200 OK):**
  ```json
  {
    "success": true,
    "data": {
      "stats": {
        "total": 120,
        "attending": 85,
        "pending": 25,
        "declined": 10
      },
      "guests": [
        {
          "id": "g-101",
          "name": "Phạm Văn A",
          "phone": "0912345678",
          "group": "Gia đình nhà Gái",
          "status": "attending",
          "tableNumber": 5
        }
      ]
    }
  }
  ```

#### `FN-GUEST-02: Thêm mới hoặc Cập nhật khách mời`
* **Endpoint:** `POST /api/v1/client/guests` hoặc `PUT /api/v1/client/guests/{id}`
* **Input Schema:**
  ```json
  {
    "name": "Trần Thị C",
    "phone": "0987654321",
    "group": "Bạn đại học",
    "status": "pending",
    "notes": "Ăn chay"
  }
  ```
* **Validation Rules:** `name` không được để trống (1-100 ký tự); `phone` nếu có phải đúng định dạng số điện thoại Việt Nam (§1.1).
  * *(v1.1.4)* Input có thêm `tableNumber` (tùy chọn, số nguyên dương). `group` ≤ 100 ký tự, `notes` ≤ 500; `status` ∈ `attending|pending|declined` (không phân biệt hoa thường), mặc định `pending`. Chuỗi rỗng lưu là `null`.
  * *(v1.1.4)* Chưa có kế hoạch → thêm khách trả `404 NOT_FOUND` ("Bạn chưa có kế hoạch cưới"); sửa khách không thuộc kế hoạch của người gọi → `404`. Thêm trả `201`, sửa trả `200`, đều với đối tượng khách như phần tử `guests[]` của FN-GUEST-01.

---

### MODULE 4: DỊCH VỤ CƯỚI & TIN NHẮN (SERVICES & MESSAGES)

#### `FN-SVC-01: Khám phá danh mục dịch vụ`
* **Endpoint:** `GET /api/v1/client/services?category={photo|decor|restaurant|dress}&keyword={text}&page=0&size=10`
* **Output:** Danh sách các gói dịch vụ có phân trang (§1.2), chỉ gồm gói `is_active = true`. Mỗi phần tử: `{ id, name, providerId, providerName, price, rating, reviewCount, address, category, thumbnailUrl, description }`.
  * *(v1.1.3)* Thêm `discountPrice` (giá sau giảm, `null` nếu không giảm — app hiển thị giá gốc gạch ngang) và `zaloUrl` = `https://zalo.me/{số}`: gói của Studio lấy `studio_settings.zalo_phone`, gói của Vendor lấy số điện thoại tài khoản Vendor (`users.phone`, sửa ở FN-AUTH-04); `null` khi chưa có số.
  * *(v1.2.0, nhiều studio — ADR-0001)* Danh mục gồm gói của **mọi studio** đang hoạt động và mọi Vendor. Gói của một studio lấy `providerName`, `address`, `zaloUrl` từ `studio_settings` **của chính studio đó**; `keyword` khớp cả tên studio. Gói của studio tạm ngưng hoặc quá hạn thuê bao không xuất hiện ở FN-SVC-01 và trả `404` ở FN-SVC-02.
  * *(v1.1.2)* `providerId` = id **tài khoản người dùng** của Vendor (dùng làm `recipientId` của FN-MSG-01); `null` với gói của Studio (`vendor_id IS NULL`, có `studio_id`) — khi đó `providerName`/`address` lấy từ `studio_settings`, `rating = 0`, `reviewCount = 0`. `category` chữ thường; giá trị khác `photo|decor|restaurant|dress` → `400`. `keyword` khớp không phân biệt hoa thường với tên gói hoặc tên nhà cung cấp (`%`, `_` là ký tự thường). `size` 1–100, mặc định 10.

#### `FN-SVC-02: Chi tiết dịch vụ`
* **Endpoint:** `GET /api/v1/client/services/{id}` — cùng schema phần tử của FN-SVC-01 (mở rộng sau: thư viện ảnh, quyền lợi gói, đánh giá). Gói không tồn tại hoặc đã tắt → `404 NOT_FOUND`.
* *(v1.1.3)* Nút "Liên hệ đặt lịch" trên màn hình chi tiết mở `zaloUrl` (app Zalo / trình duyệt) cho cả gói Studio lẫn Vendor; `zaloUrl = null` → ẩn nút. Gói của Vendor còn có nút "Yêu cầu báo giá" (FN-VND-01). (Trước đây nút gọi FN-MSG-01 — tạm ngừng, xem FN-MSG-01.)

#### `FN-MSG-01: Nhắn tin giữa Cặp đôi và Studio/Vendor`
* *(v1.1.3)* **Chưa mở trên app:** chat trong app hiện chỉ có trợ lý AI (FN-PLAN-03); Cặp đôi liên hệ Studio/Vendor qua Zalo (`zaloUrl`, FN-SVC-02). App ẩn tab "Tin nhắn" của Vendor; backend giữ nguyên endpoint dưới đây để mở lại sau.
* **Endpoint:** `POST /api/v1/messages/send`
* **Giao thức:** Hỗ trợ REST API và WebSocket STOMP (`/app/chat`, `/topic/messages/{roomId}`).
* **Input Schema:**
  ```json
  {
    "recipientId": "vendor-uuid-...",
    "content": "Chào Lumière Studio, gói Pre-wedding Đà Lạt còn lịch vào cuối tuần tháng 10 không ạ?",
    "attachmentUrl": null
  }
  ```
* **Business Logic:** Lưu tin nhắn vào `chat_messages`, cập nhật `last_message_at` của phòng chat, đẩy thông báo thời gian thực qua WebSocket và gửi Push Notification nếu người nhận không online.
* *(v1.1.2)* **Quy tắc bổ sung:** `ROLE_COUPLE`/`ROLE_VENDOR`; chỉ nhắn giữa Cặp đôi ↔ Vendor, người nhận phải tồn tại và đang hoạt động, khác người gửi — ngược lại `400 INVALID_RECIPIENT`. `content` 1–2000 ký tự, `attachmentUrl` ≤ 500. Mỗi cặp người dùng có đúng một phòng (`chat_rooms`). Trả `201 { id, roomId, senderId, recipientId, content, attachmentUrl, createdAt }`; cùng nội dung được phát tới `/topic/messages/{roomId}` sau khi lưu. Người nhận không có phiên WebSocket đang mở → thông báo `kind = message` (tiêu đề = tên người gửi) được lưu vào hộp thư + Push.
* *(v1.1.2)* **STOMP:** frame `CONNECT` mang header `Authorization: Bearer <accessToken>`; chỉ thành viên phòng mới `SUBSCRIBE` được `/topic/messages/{roomId}`; `SEND /app/chat` cùng body với REST; lỗi trả về `/user/queue/errors` theo envelope §1.2.

#### `FN-NOTI-01: Hộp thư thông báo trong ứng dụng`
* **Endpoint:** `GET /api/v1/client/notifications?page=0&size=20` — người dùng đã đăng nhập, mới nhất trước.
* **Item:** `{ "id", "title", "body", "kind": "ai|message|sync|reminder", "isRead": false, "createdAt" }` — `kind` quyết định icon trên app (gợi ý AI, tin nhắn mới, đồng bộ bạn đời, nhắc việc/đến hạn).
* Mọi thông báo gửi qua Push (FCM) đều được lưu tại đây để xem lại. Đánh dấu đã đọc: `PATCH /api/v1/client/notifications/{id}/read`.

#### `FN-NOTI-02: Thiết bị nhận thông báo đẩy (FCM)` ✅ *(v1.1.5)*
* **Mục tiêu:** Thông báo trong hộp thư (FN-NOTI-01) đồng thời được đẩy tới điện thoại qua Firebase Cloud Messaging, kể cả khi app đang đóng; các sự kiện đồng bộ (FN-PLAN-05) tới máy bạn đời. Thiết lập project: `docs/setup/google-cloud-firebase.md`.
* **Bảng `device_tokens`:** `id`, `user_id` (FK `users`, `ON DELETE CASCADE`), `token` (FCM registration token, ≤ 4096, **unique**), `platform` (`ANDROID|IOS`), `created_at`, `updated_at` (lần đăng ký gần nhất).
* **Đăng ký:** `PUT /api/v1/users/me/devices` — người dùng đã đăng nhập (kể cả chưa chọn vai trò). Input `{ "token": "fcm-token…", "platform": "ANDROID" }`.
  * `token` bắt buộc, ≤ 4096; `platform` ∈ `ANDROID|IOS` (sai → `400`).
  * Upsert theo `token`: token đã thuộc người khác (máy đổi tài khoản) → chuyển sang người gọi. Mỗi người dùng tối đa 10 thiết bị; vượt thì xóa thiết bị có `updated_at` cũ nhất.
  * Trả `200` (không có `data`). App gọi sau khi đăng nhập / khôi phục phiên và mỗi khi FCM cấp token mới (`onTokenRefresh`).
* **Hủy đăng ký:** `DELETE /api/v1/users/me/devices?token=…` — xóa token **của chính mình** (token không có hoặc của người khác → vẫn `200`, không tiết lộ gì). App gọi khi đăng xuất, **trước** khi xóa access token.
* **Gửi (backend):** FCM HTTP v1 `POST https://fcm.googleapis.com/v1/projects/{projectId}/messages:send`, xác thực bằng service account (OAuth2, scope `https://www.googleapis.com/auth/firebase.messaging`).
  * Thông báo (FN-NOTI-01): `notification = { title, body }`, `data = { "type": "notification", "kind": "<kind>", "notificationId": "<uuid>" }`, Android `priority = HIGH`.
  * Sự kiện đồng bộ: chỉ `data` (FN-PLAN-05).
  * Gửi **sau khi transaction commit**, bất đồng bộ; lỗi gửi chỉ ghi log, không làm hỏng request. Chỉ xóa token khi FCM chỉ rõ lỗi do token (`UNREGISTERED`, hoặc `400` báo registration token không hợp lệ); `404`/`400` vì lý do khác (sai `project-id`, nội dung tin sai) → giữ token, chỉ ghi log.
  * Cấu hình `app.fcm.project-id` + `app.fcm.credentials-file`; để trống → chỉ ghi log (môi trường dev/test).
* **App:** chỉ bật khi build với `--dart-define=FCM_ENABLED=true` (cần `google-services.json` / `GoogleService-Info.plist`). Xin quyền thông báo (Android 13+, iOS) ngay sau khi đăng nhập lần đầu; từ chối → không đăng ký token, app vẫn chạy bình thường. App đang mở: thông báo hiển thị dạng snack/banner trong app và làm mới chuông thông báo; bấm thông báo khi app đóng → mở màn hình Thông báo.
* *(v1.1.2)* `data` theo dạng phân trang §1.2 (`size` 1–100, mặc định 20). Mọi người dùng đã đăng nhập (kể cả chưa chọn vai trò) đều có hộp thư; chỉ thấy thông báo của mình (`notifications.recipient_user_id`), thông báo của người khác → `404`. `PATCH .../read` trả về phần tử đã cập nhật. Thông báo không có `kind` hiển thị như `reminder`.

### MODULE 4B: KHÔNG GIAN VENDOR — BÁO GIÁ & DỰ ÁN (VENDOR WORKSPACE) *(v1.1.3)*
Luồng: Cặp đôi gửi **Yêu cầu báo giá** (Quote Request) cho một gói dịch vụ của Vendor → Vendor báo giá hoặc từ chối → Cặp đôi chấp nhận báo giá → hệ thống tạo **Dự án** (Vendor Project) cho Vendor đó. Trạng thái theo §1.6. Chỉ gói của Vendor (`vendor_id IS NOT NULL`) mới nhận yêu cầu báo giá; với gói của Studio, Studio chăm sóc tiếp trong CRM. Cặp đôi trao đổi với Studio và Vendor qua Zalo (`zaloUrl`, FN-SVC-02), không qua chat trong app.
* Thanh toán giữa Cặp đôi và Vendor diễn ra **ngoài app**: không có cọc hay công nợ, `agreed_price` chỉ để ghi nhận và tính doanh thu.
* Dự án chưa tự thêm vào ngân sách kế hoạch cưới (Budget Item) — để bản sau.

```mermaid
flowchart LR
    Q1["Couple gửi yêu cầu<br/>PENDING"] -->|"Vendor báo giá"| Q2["QUOTED"]
    Q1 -->|"Vendor từ chối"| QX["DECLINED"]
    Q2 -->|"Couple chấp nhận"| Q3["ACCEPTED"] --> P1["Vendor Project<br/>UPCOMING"]
    P1 --> P2["IN_PROGRESS"] --> P3["COMPLETED"]
```

**Bảng dữ liệu** (migration mới trong `backend-common`):
* `quote_requests`: `id`, `couple_user_id` (FK `users`), `vendor_profile_id` (FK `vendor_profiles`), `service_package_id` (FK `service_packages`), `package_name` (chụp tại thời điểm gửi), `event_date` (Date, nullable), `venue` (≤ 255, nullable), `guest_count` (Int, nullable), `message` (≤ 1000, nullable), `status` (`QuoteRequestStatus`), `quoted_price` (`NUMERIC(15,0)`, nullable), `vendor_note` (≤ 1000, nullable), `responded_at` (nullable), `created_at`, `updated_at`.
* `vendor_projects`: `id`, `quote_request_id` (FK, unique), `vendor_profile_id`, `couple_user_id`, `service_package_id`, `package_name`, `couple_name` (chụp `users.full_name` của cặp đôi), `event_date` (Date, bắt buộc), `venue` (nullable), `agreed_price` (`NUMERIC(15,0)`), `status` (`VendorProjectStatus`), `cancel_requested_at` (nullable), `cancel_reason` (≤ 500, nullable), `created_at`, `updated_at`.
* `service_packages` thêm `discount_price` (`NUMERIC(15,0)`, nullable — giá sau giảm; `null` = không giảm). `studio_settings` thêm `zalo_phone` (nullable).

**Đối tượng trả về:**
* `QuoteRequestDto`: `{ id, coupleName, packageId, packageName, vendorName, eventDate, venue, guestCount, message, status, quotedPrice, vendorNote, createdAt, respondedAt }`.
* `VendorProjectDto`: `{ id, coupleName, vendorName, packageName, eventDate, venue, agreedPrice, status, quoteRequestId, cancelRequestedAt, cancelReason }`.
* `VendorServiceDto`: `{ id, name, category, type, price, discountPrice, description, features, thumbnailUrl, isActive, projectCount }`.

#### `FN-VND-01: Gửi yêu cầu báo giá` ✅
* **Endpoint:** `POST /api/v1/client/quote-requests` — `ROLE_COUPLE`.
* **Input:** `{ "servicePackageId": "uuid", "eventDate": "2026-12-20", "venue": "Trung tâm tiệc cưới White Palace", "guestCount": 300, "message": "Bên mình cần trang trí cổng hoa và sân khấu" }`.
* **Validation:** `servicePackageId` bắt buộc; `eventDate` tùy chọn, không trước hôm nay (`400 BAD_REQUEST`); `venue` ≤ 255; `guestCount` 1–5000; `message` ≤ 1000.
* **Business Rules:**
  * Gói không tồn tại hoặc `is_active = false` → `404 NOT_FOUND`. Gói của Studio (`vendor_id IS NULL`) → `400 PACKAGE_NOT_QUOTABLE`.
  * Cặp đôi đã có yêu cầu `PENDING`/`QUOTED` cho cùng gói → `409 QUOTE_ALREADY_OPEN` (kèm `data.existingId`).
  * Tạo yêu cầu `PENDING`, chụp `package_name`. Gửi thông báo vào hộp thư của Vendor (`kind = message`, tiêu đề "Yêu cầu báo giá mới", nội dung gồm tên cặp đôi và tên gói) + Push.
* **Output (201):** `QuoteRequestDto`.

#### `FN-VND-02: Danh sách yêu cầu báo giá` ✅
* **Cặp đôi:** `GET /api/v1/client/quote-requests?status=&page=0&size=20` — `ROLE_COUPLE`, chỉ yêu cầu của mình.
* **Vendor:** `GET /api/v1/client/vendor/quote-requests?status=&page=0&size=20` — `ROLE_VENDOR`, chỉ yêu cầu gửi tới hồ sơ Vendor của mình.
* Phân trang §1.2, mới nhất trước. `status` (tùy chọn) là một giá trị `QuoteRequestStatus`; giá trị khác → `400`.
* Chi tiết: `GET /api/v1/client/quote-requests/{id}` (cặp đôi gửi) và `GET /api/v1/client/vendor/quote-requests/{id}` (Vendor nhận). Yêu cầu không thuộc người gọi → `404 NOT_FOUND`.

#### `FN-VND-03: Báo giá, Từ chối, Chấp nhận & Hủy yêu cầu` ✅
* **Vendor báo giá:** `POST /api/v1/client/vendor/quote-requests/{id}/quote` — `{ "quotedPrice": 18000000, "vendorNote": "Đã gồm vận chuyển nội thành" }`. `quotedPrice > 0` (bắt buộc), `vendorNote` ≤ 1000. Cho phép khi `PENDING` hoặc `QUOTED` (báo lại giá mới). Ghi `responded_at`. Thông báo cho cặp đôi (`kind = message`, "Đã có báo giá").
* **Vendor từ chối:** `POST /api/v1/client/vendor/quote-requests/{id}/decline` — `{ "vendorNote": "Ngày này bên mình đã kín lịch" }` (tùy chọn). Từ `PENDING`/`QUOTED` → `DECLINED`. Thông báo cho cặp đôi.
* **Cặp đôi chấp nhận:** `POST /api/v1/client/quote-requests/{id}/accept` — chỉ khi `QUOTED` và yêu cầu có `eventDate` (nếu thiếu: body `{ "eventDate": "YYYY-MM-DD", "venue": "..." }` bắt buộc `eventDate`, không trước hôm nay). Chuyển `ACCEPTED` và tạo **một** Vendor Project `UPCOMING` với `agreed_price = quoted_price`, `couple_name`, `package_name`, `event_date`, `venue` lấy từ yêu cầu. *(v1.1.4)* `venue` gửi kèm (không rỗng) **cập nhật** địa điểm của yêu cầu và dự án, kể cả khi yêu cầu đã có ngày (cặp đôi thường chốt địa điểm muộn); `eventDate` gửi kèm chỉ dùng khi yêu cầu **chưa có** ngày, ngược lại bị bỏ qua. Thông báo cho Vendor ("Báo giá đã được chấp nhận"). Trả `201` + `VendorProjectDto`.
* **Cặp đôi hủy:** `POST /api/v1/client/quote-requests/{id}/cancel` — từ `PENDING`/`QUOTED` → `CANCELLED`.
* Mọi chuyển trạng thái khác → `409 INVALID_STATUS_TRANSITION`. Yêu cầu không thuộc người gọi → `404 NOT_FOUND`. Hai thao tác đồng thời trên cùng yêu cầu: khóa dòng (`SELECT … FOR UPDATE`) hoặc `@Version` → `409 CONCURRENT_MODIFICATION`.

#### `FN-VND-04: Quản lý Dự án của Vendor` ✅
* **Danh sách:** `GET /api/v1/client/vendor/projects?status=UPCOMING|IN_PROGRESS|COMPLETED|CANCELLED&page=0&size=20` — `ROLE_VENDOR`, chỉ dự án của mình, sắp xếp `event_date` tăng dần (dự án `COMPLETED`/`CANCELLED` giảm dần). Màn hình "Dự án" có 3 tab *Sắp tới / Đang làm / Hoàn thành* tương ứng `UPCOMING / IN_PROGRESS / COMPLETED`.
* **Cập nhật trạng thái:** `PATCH /api/v1/client/vendor/projects/{id}/status` — `{ "status": "IN_PROGRESS|COMPLETED|CANCELLED" }`, theo §1.6. Thông báo cho cặp đôi khi dự án chuyển `COMPLETED` hoặc `CANCELLED`. Chuyển `IN_PROGRESS`/`COMPLETED` khi đang có yêu cầu hủy → coi như từ chối yêu cầu đó *(v1.1.4)* và báo cho cặp đôi "Yêu cầu hủy dự án bị từ chối".
  * *(v1.1.4)* Thiếu `status` → `400` trên trường `status`; `UPCOMING` là giá trị hợp lệ nhưng luôn bị từ chối (`409 INVALID_STATUS_TRANSITION`); giá trị không thuộc `VendorProjectStatus` → `400 BAD_REQUEST` (body không đọc được, không có `errors[]`).
* **Cặp đôi xem:** `GET /api/v1/client/vendor-projects?page=0&size=20` — `ROLE_COUPLE`, các dự án của mình (để biết nhà cung cấp nào đã chốt), phân trang §1.2, theo `event_date` tăng dần.
* **Cặp đôi xin hủy dự án** (Vendor phải duyệt):
  * `POST /api/v1/client/vendor-projects/{id}/cancel-request` — `ROLE_COUPLE`, `{ "reason": "Đổi địa điểm tổ chức" }` (bắt buộc, ≤ 500). Chỉ khi `UPCOMING`/`IN_PROGRESS` và chưa có yêu cầu hủy đang chờ, nếu không `409 INVALID_STATUS_TRANSITION`. Ghi `cancel_requested_at`, `cancel_reason`; trạng thái **giữ nguyên**. Thông báo cho Vendor ("Cặp đôi xin hủy dự án").
  * `POST /api/v1/client/vendor/projects/{id}/cancel-request/approve` — `ROLE_VENDOR`: dự án → `CANCELLED`. `.../cancel-request/reject` — xóa yêu cầu, dự án tiếp tục. Không có yêu cầu đang chờ → `409 INVALID_STATUS_TRANSITION`. Thông báo kết quả cho cặp đôi.

#### `FN-VND-05: Bảng điều khiển Vendor & Gói dịch vụ của Vendor` ✅
* **Dashboard:** `GET /api/v1/client/vendor/dashboard` — `ROLE_VENDOR`.
  ```json
  {
    "monthlyRevenue": 54000000,
    "newRequestCount": 3,
    "rating": 4.8,
    "quoteRequests": [ /* tối đa 5 QuoteRequestDto PENDING, mới nhất trước */ ],
    "upcoming": [ /* tối đa 5 VendorProjectDto UPCOMING, event_date gần nhất trước */ ]
  }
  ```
  * `monthlyRevenue` = tổng `agreed_price` của các dự án `COMPLETED` có `event_date` trong tháng hiện tại (§1.1 múi giờ). `newRequestCount` = số yêu cầu `PENDING`. `rating` lấy từ `vendor_profiles`.
* **Gói của Vendor:** `GET /api/v1/client/vendor/services` — các gói của Vendor (kể cả đang tắt), mỗi phần tử `VendorServiceDto`, trong đó `projectCount` = số Vendor Project không `CANCELLED` của gói.
* **Tạo / sửa gói:** `POST /api/v1/client/vendor/services` (201) và `PUT /api/v1/client/vendor/services/{id}` — `ROLE_VENDOR`, body `{ name, category, type, price, discountPrice, description, features, thumbnailUrl }`. Gói mới `isActive = true`, `vendor_id` = hồ sơ của người gọi. Gói không thuộc Vendor → `404`.
  * Validation: `name` 1–100; `category` ∈ `photo|decor|restaurant|dress`; `type` ≤ 50 (tùy chọn); `price` > 0; `discountPrice` tùy chọn, `0 < discountPrice < price` (`400` trên `discountPrice`), gửi `null` để bỏ giảm giá; `description` ≤ 2000; `features` ≤ 20 mục, mỗi mục ≤ 200; `thumbnailUrl` ≤ 500 (URL ảnh; tải ảnh lên là chức năng khác).
  * Sửa giá hay giảm giá không ảnh hưởng yêu cầu báo giá và dự án đã có (đã chụp `package_name`, giá chốt riêng).
* **Bật/tắt gói:** `PATCH /api/v1/client/vendor/services/{id}/active` — `{ "isActive": false }`. Gói không thuộc Vendor → `404`. Gói tắt không xuất hiện ở FN-SVC-01 và không nhận yêu cầu báo giá mới; yêu cầu và dự án đang mở không bị ảnh hưởng.

---

## PHẦN B: ADMIN & STUDIO MANAGEMENT FUNCTIONS (LUMIÈRE STUDIOS)

> Tất cả endpoint Phần B có tiền tố `/api/v1/admin` (trừ §FN-PUB-CONTR-01 và Module 5B `/api/v1/platform`) và yêu cầu header `Authorization: Bearer <accessToken>` của `ROLE_ADMIN` hoặc `ROLE_STAFF`. Quyền chi tiết theo §1.5.
>
> **Nhiều studio (v1.2.0, ADR-0001):** một hệ thống, một DB, nhiều studio. Mỗi tài khoản `ROLE_ADMIN`/`ROLE_STAFF` thuộc đúng một studio (`users.studio_id`) và **mọi** endpoint `/api/v1/admin/**` chỉ đọc/ghi dữ liệu của studio đó: lịch hẹn, hợp đồng, khách hàng, kho, nhân sự, sổ quỹ (lọc tự động bằng Hibernate `@TenantId` trên cột `studio_id`), gói dịch vụ, thông báo, tài khoản, cài đặt và Zalo OA (lọc theo `studio_id`). Bản ghi của studio khác được coi như không tồn tại → `404` hoặc danh sách rỗng, không bao giờ `403`. Studio tạm ngưng/quá hạn → `403 STUDIO_SUSPENDED`.

### MODULE 5A: XÁC THỰC & TÀI KHOẢN QUẢN TRỊ (ADMIN AUTH & ACCOUNTS)

#### `FN-ADM-AUTH-01: Đăng nhập Web Admin` ⚠️
* **Endpoint:** `POST /api/v1/admin/auth/login` — Public.
* **Input:** `{ "email": "admin@lumiere.vn", "password": "Admin@123" }` — `email` bắt buộc, đúng định dạng; `password` 6–100 ký tự.
* **Business Logic:**
  1. Tìm user theo email (không phân biệt hoa thường). Không có, sai mật khẩu, **hoặc** vai trò không phải `ROLE_ADMIN`/`ROLE_STAFF` → `401 INVALID_CREDENTIALS` (cùng thông điệp).
  2. `is_active = false` → `403 ACCOUNT_LOCKED`. *(v1.2.0)* Studio của tài khoản tạm ngưng hoặc quá hạn → `403 STUDIO_SUSPENDED`; mỗi request cũng kiểm tra lại (studio bị khóa giữa phiên → `403 STUDIO_SUSPENDED`, làm mới token → `401`). Vai trò `ROLE_PLATFORM_ADMIN` cũng đăng nhập ở đây.
  3. Chống dò mật khẩu: sai 5 lần liên tiếp → khóa đăng nhập 15 phút (`locked_until`), trả `429 TOO_MANY_ATTEMPTS`; đăng nhập đúng reset `failed_login_count`. Giới hạn thêm 20 request/phút/IP ở gateway.
  4. Sinh `accessToken` (JWT HS256, 2 giờ, issuer `app.jwt.issuer`, claim `sub`=userId, `email`, `name`, `roles` (mảng `ROLE_*`), `staffId` (khi tài khoản gắn nhân sự), `studioId` (*v1.2.0*, tài khoản của studio; không có với `ROLE_PLATFORM_ADMIN`), `typ=access`) và `refreshToken` (30 ngày, cùng claim, `typ=refresh`; *(v1.1)* thêm claim `jti`). Resource server chỉ chấp nhận token `typ=access`.
  5. Lưu `jti` của refresh token vào bảng `refresh_tokens` (dùng chung với FN-AUTH-07; job xoá dòng hết hạn quá 7 ngày). Cập nhật `last_login_at`.
  6. Nếu `must_change_password = true` (mật khẩu tạm của FN-ADM-USER-01): vẫn trả token nhưng `user.mustChangePassword = true`; mọi API khác ngoài `change-password`/`me`/`logout`/`logout-all` trả `403 PASSWORD_CHANGE_REQUIRED`. Kiểm tra theo DB ở mỗi request, nên đặt lại mật khẩu cũng chặn ngay các access token đang dùng.
* **Output (200):** `{ "accessToken", "refreshToken", "user": { "id", "name", "email", "role", "mustChangePassword", "staffId" } }`. `staffId` = hồ sơ nhân sự gắn với tài khoản, `null` nếu không có *(v1.2.2)*.

#### `FN-ADM-AUTH-02: Làm mới token (Refresh, có xoay vòng)` ✅
* **Endpoint:** `POST /api/v1/admin/auth/refresh` — Public. Input: `{ "refreshToken": "..." }`.
* **Logic:** Token phải hợp lệ, `type=refresh`, user còn active và dòng `jti` trong `refresh_tokens` chưa dùng, chưa thu hồi. Thành công: đánh dấu `used_at`, cấp cặp token mới (rotation). Nếu một `jti` đã dùng được gửi lại **sau 60 giây** (dấu hiệu token bị đánh cắp) → thu hồi **toàn bộ** refresh token của user; gửi lại trong 60 giây (hai tab cùng làm mới) chỉ bị từ chối. Lỗi → `401 INVALID_REFRESH_TOKEN`.
* Frontend: chỉ một request refresh tại một thời điểm (single-flight); refresh thất bại → nếu tab khác vừa lưu cặp token mới thì dùng cặp đó, ngược lại xóa token và về trang đăng nhập.

#### `FN-ADM-AUTH-03: Thông tin người dùng hiện tại` ✅
* *(v1.2.3)* `user` (ở đây, `login`, `refresh`, `change-password`) có thêm `permissions`: các quyền đang có hiệu lực (§1.5); `ROLE_PLATFORM_ADMIN` → `[]`.
* **Endpoint:** `GET /api/v1/admin/auth/me` → `user` như FN-ADM-AUTH-01.

#### `FN-ADM-AUTH-04: Đăng xuất & Đổi mật khẩu` ✅
* `POST /api/v1/admin/auth/logout` — Public, body `{ "refreshToken": "..." }`, đánh dấu thu hồi `jti`. Luôn trả 200 (idempotent).
* `POST /api/v1/admin/auth/logout-all` — thu hồi mọi refresh token của chính mình.
* `POST /api/v1/admin/auth/change-password` — `{ "currentPassword", "newPassword" }`. `currentPassword` sai → `400 WRONG_PASSWORD`. Chính sách mật khẩu: 8–100 ký tự, có chữ và số, khác mật khẩu hiện tại. Thành công: thu hồi mọi refresh token và trả cặp token mới (`{ accessToken, refreshToken, user }`) cho phiên đang đổi; đặt `must_change_password = false`. Web: tài khoản có `mustChangePassword` chỉ thấy hộp thoại đổi mật khẩu (hoặc đăng xuất) cho tới khi đổi xong.
* Access token còn hiệu lực tối đa 2 giờ sau khi thu hồi (chấp nhận được); khóa tài khoản có hiệu lực ngay vì mọi request đọc lại tài khoản trong DB: `is_active = false`, hoặc vai trò / nhân sự gắn khác với token → `401` (frontend làm mới token để nhận vai trò mới).
* **Tài khoản đầu tiên** (DB mới): backend tạo một `ROLE_PLATFORM_ADMIN` (*v1.2.0*; trước đây là `ROLE_ADMIN`) từ biến môi trường `ADMIN_EMAIL` / `ADMIN_PASSWORD` khi chưa có platform admin nào; sau đó bỏ qua hai biến này. Platform admin tạo studio và quản lý đầu tiên của studio (Module 5B). Quên mật khẩu platform admin: thêm `ADMIN_RESET_PASSWORD=true` cùng `ADMIN_EMAIL` (của platform admin hiện có) và `ADMIN_PASSWORD` mới, khởi động lại — mật khẩu bị ghi đè, tài khoản mở khoá, mọi refresh token bị thu hồi; email không phải platform admin thì backend dừng khởi động.

#### `FN-ADM-USER-01: Quản lý Tài khoản đăng nhập` ✅
* **Quyền:** `ROLE_ADMIN`. Màn hình: *Cài đặt → Tài khoản*.
* **Endpoints:**
  * `GET /api/v1/admin/users?page&size&role&active` — phân trang (`size` mặc định 20, tối đa 100), chỉ tài khoản `ROLE_ADMIN`/`ROLE_STAFF` (không có tài khoản mobile). Item: `{ id, email, name, role, staffId, staffName, staffCode, staffPosition, isActive, lastLoginAt }` (`staffCode`, `staffPosition` *v1.2.2*), thêm `permissions` *(v1.2.3)*: các quyền đang có hiệu lực theo thứ tự bảng §1.5 (Quản lý: tất cả).
  * `POST /api/v1/admin/users` — `{ "email", "name", "role": "ROLE_STAFF|ROLE_ADMIN", "staffId": "uuid|null", "permissions": ["BOOKING_CREATE", …] }`. Sinh mật khẩu tạm 12 ký tự ngẫu nhiên (có chữ và số, bỏ ký tự dễ nhầm `0/O/1/l/I`), trả về **một lần**: `201 { user: <item>, temporaryPassword }`, `must_change_password = true`. Email trùng (không phân biệt hoa thường, kể cả tài khoản mobile) → `409 EMAIL_EXISTS`. `role` khác hai giá trị trên → `400`. *(v1.2.2)* Body nhận thêm `phone` (§1.1, tùy chọn). `ROLE_STAFF` luôn gắn hồ sơ nhân sự: không gửi `staffId` thì bắt buộc `phone` (thiếu → `400`, lỗi trường `phone`), hệ thống tự tạo hồ sơ `NV-xxx` với `name`, `phone`, `position = "Nhân viên"` rồi gắn vào tài khoản. `staffId` không tồn tại → `404`; mỗi nhân sự gắn tối đa 1 tài khoản → `409 STAFF_ALREADY_LINKED`.
  * `PATCH /api/v1/admin/users/{id}` — `{ "name", "role", "isActive", "staffId" }`, **gửi đủ cả bốn trường** (`staffId: null` = bỏ gắn nhân sự; *(v1.2.2)* `ROLE_STAFF` không bỏ gắn được → `400`, lỗi trường `staffId`; riêng tài khoản cũ chưa từng gắn vẫn khóa được với `isActive: false`). Email không đổi được. Khóa tài khoản → thu hồi mọi refresh token. Trả item.
  * `POST /api/v1/admin/users/{id}/reset-password` — sinh mật khẩu tạm mới như trên (`{ user, temporaryPassword }`), bật lại `must_change_password`, mở khóa đăng nhập sai và thu hồi mọi refresh token.
* *(v1.2.3)* **`permissions`** (§1.5) trong `POST` và `PATCH`: danh sách đầy đủ, thay toàn bộ danh sách cũ; giá trị lạ hoặc `null` trong danh sách → `400`. Bỏ trống trường: tài khoản mới, hoặc Quản lý vừa bị hạ xuống, nhận mẫu Nhân viên; nhân viên đang có thì giữ nguyên. Với `ROLE_ADMIN` trường này bị bỏ qua và quyền cũ bị xóa.
  * Giao diện: chọn *Quản lý*, hoặc mẫu *Leader* / *Nhân viên* rồi bật/tắt từng ô. Danh sách hiện "Quản lý", "Leader", "Nhân viên", hoặc "Tùy chỉnh" khi khác cả hai mẫu. Menu và nút ẩn theo quyền; người đang mở trang thấy menu mới khi tải lại.
* *(v1.2.0)* Chỉ thấy và sửa tài khoản **của studio mình**; tài khoản mới thuộc studio của người tạo. Email vẫn duy nhất trên toàn hệ thống (trùng với tài khoản của studio khác hay tài khoản mobile → `409 EMAIL_EXISTS`).
* **Quy tắc:** Không tự khóa/hạ quyền chính mình → `409 CANNOT_MODIFY_SELF`. Mỗi studio luôn còn ≥ 1 `ROLE_ADMIN` đang active → `409 LAST_ADMIN`. Không xóa cứng tài khoản (giữ lịch sử nhật ký). *(v1.2, chưa làm — cùng §3.2)* Mọi thao tác ghi nhật ký.

---

### MODULE 5B: QUẢN TRỊ NỀN TẢNG — NHIỀU STUDIO (PLATFORM) *(v1.2.0, ADR-0001)*

> Endpoint tiền tố `/api/v1/platform`, chỉ `ROLE_PLATFORM_ADMIN` (chủ sản phẩm; không thuộc studio nào, không dùng được `/api/v1/admin/**` ngoài `auth/me`, `change-password`, `logout`, `logout-all`). Web: màn *Quản trị nền tảng* (`/platform`), tài khoản này chỉ thấy màn đó. Bảng `studios` (`id`, `status` `ACTIVE|SUSPENDED`, `subscription_expires_at`); hồ sơ studio ở `studio_settings` (khóa `studio_id`). Thu tiền thuê bao làm ngoài hệ thống.

#### `FN-PLT-01: Danh sách & tạo studio` ✅
* `GET /api/v1/platform/studios` → `[{ id, name, logo, status, subscriptionExpiresAt, usable, adminCount, createdAt }]`, cũ nhất trước. `usable` = `status = ACTIVE` và (`subscriptionExpiresAt` null hoặc ≥ hôm nay); `name` từ `studio_settings`.
* `POST /api/v1/platform/studios` *(v1.2.1)* — `{ "name" (1–200), "subscriptionExpiresAt": "YYYY-MM-DD|null", "logo": "data URL|null", "address" (≤255), "taxCode" (≤20), "legalRepresentative" (≤100), "bankInfo" (≤500), "admins": [{ "email" (≤255), "name" (1–100) }] (1–10) }` → `201 { studio, admins: [{ user, temporaryPassword }] }`. Trong một transaction: tạo studio `ACTIVE`, dòng `studio_settings` (thông tin hợp đồng bỏ trống = "Chưa cập nhật", quản lý tự điền ở FN-ADM-SET-01) và một tài khoản `ROLE_ADMIN` cho mỗi quản lý với mật khẩu tạm như FN-ADM-USER-01. Email trùng nhau trong danh sách (không phân biệt hoa thường) → `400 BAD_REQUEST`, lỗi trường `admins`; email đã có tài khoản → `409 EMAIL_EXISTS`; logo sai → `400` (lỗi trường `logo`). Lỗi nào cũng không tạo gì. Nhân viên do quản lý studio tự thêm (FN-ADM-USER-01).
* `logo`: data URL `data:image/png;base64,…` hoặc `data:image/jpeg;base64,…` (không nhận WebP: PDF không vẽ được), giải mã ≤ 204 800 byte (200 KB), header ảnh đọc được và mỗi cạnh ≤ 1024 px (chặn file nhỏ khai kích thước lớn làm nặng việc tạo PDF); web thu nhỏ còn cạnh dài 256 px trước khi gửi; sai → `400 BAD_REQUEST`, lỗi trường `logo`. Lưu ở `studio_settings.logo` (`bytea`) + `logo_content_type` (migration V19).

#### `FN-PLT-02: Tạm ngưng / kích hoạt / gia hạn studio` ✅
* `PATCH /api/v1/platform/studios/{id}` — `{ "status": "ACTIVE|SUSPENDED", "subscriptionExpiresAt": "YYYY-MM-DD|null", "name"?, "logo"? }` (luôn gửi đủ hai trường đầu; `null` = không giới hạn). *(v1.2.1)* `name` (≤200) và `logo` tuỳ chọn: không gửi / `null` = giữ nguyên, `logo = ""` = xoá logo; `name` toàn khoảng trắng → `400`. Trả phần tử như FN-PLT-01. Studio không tồn tại → `404`.
* Studio không `usable` → người của studio nhận `403 STUDIO_SUSPENDED` (FN-ADM-AUTH-01); gói của studio ẩn khỏi danh mục mobile (FN-SVC-01). Dữ liệu được giữ nguyên.

#### `FN-PLT-03: Thêm quản lý cho studio` ✅
* `POST /api/v1/platform/studios/{id}/admins` — `{ "email", "name" }` → `201 { user, temporaryPassword }` (`ROLE_ADMIN` của studio đó, phải đổi mật khẩu khi đăng nhập lần đầu). Dùng khi studio mất quyền truy cập quản lý duy nhất. `404` nếu không có studio.

---

### MODULE 5: BẢNG ĐIỀU HÀNH & KẾ TOÁN (DASHBOARD & FINANCIALS)

#### `FN-ADM-DASH-01: Thống kê chỉ số điều hành (Executive KPIs)` ✅
* **Endpoint:** `GET /api/v1/admin/dashboard/stats`
* **Quyền truy cập:** `ROLE_ADMIN`
* **Output Schema (200 OK):**
  ```json
  {
    "success": true,
    "data": {
      "monthlyRevenue": { "amount": 245000000, "formatted": "245.000.000đ", "trendPercentage": 12.5, "isIncrease": true },
      "activeContractsCount": { "value": 42, "trendPercentage": 5.0, "isIncrease": true },
      "pendingLeadsCount": { "value": 8, "trendPercentage": -2.0, "isIncrease": false },
      "costumeRentalRate": { "percentage": 78.0, "trendPercentage": 15.0, "isIncrease": true }
    }
  }
  ```
* **Công thức nghiệp vụ** ("tháng này"/"tháng trước" = tháng dương lịch theo §1.1):
  * `monthlyRevenue.amount`: Tổng `amount` các `payment_transactions` loại `INCOME` có `transaction_date` trong tháng này. *(v1.1 — khi có hủy phiếu FN-ADM-FIN-03: loại phiếu đã hủy, `voided_at IS NULL`.)*
  * `activeContractsCount.value`: Số hợp đồng ở trạng thái `DEPOSITED` hoặc `IN_PROGRESS` tại thời điểm truy vấn. Trend so sánh số hợp đồng **ký** (`contract_date`) trong tháng này với tháng trước.
  * `pendingLeadsCount.value`: Số khách ở giai đoạn `NEW_LEAD` hoặc `IN_CONSULTATION`. Trend so sánh số khách mới tạo trong tháng này (thuộc 2 giai đoạn trên) với tháng trước.
  * `costumeRentalRate.percentage`: `(Số váy + vest đang IN_USE hôm nay / Tổng số váy + vest) * 100`; `IN_USE` suy ra từ lịch giữ đồ (§FN-ADM-ASSET-01). Không tính thiết bị máy ảnh. Bằng `0` khi kho không có trang phục. Trend = **chênh lệch điểm phần trăm** so với cùng ngày tháng trước (`hôm_nay − cùng_ngày_tháng_trước`), không phải tỉ lệ tăng trưởng.
  * `trendPercentage` (3 chỉ số đầu): `((Tháng_Này − Tháng_Trước) / Tháng_Trước) * 100`. **Khi `Tháng_Trước = 0`:** trả `100` nếu `Tháng_Này > 0`, trả `0` nếu cả hai bằng 0 (không bao giờ trả `Infinity`/`NaN`).
  * Mọi phần trăm làm tròn 1 chữ số thập phân (`HALF_UP`). `isIncrease = trendPercentage >= 0`.

#### `FN-ADM-DASH-02: Biểu đồ doanh thu 12 tháng` ✅
* **Endpoint:** `GET /api/v1/admin/dashboard/revenue-chart?year=2026` (`year` mặc định năm hiện tại) — `ROLE_ADMIN`.
* **Output:** Luôn đủ 12 phần tử, tháng không có doanh thu trả `0`: `[ { "month": 1, "amount": 180000000 }, ..., { "month": 12, "amount": 0 } ]`. Cùng điều kiện lọc với `monthlyRevenue`.

#### `FN-ADM-DASH-03: Dashboard nhân viên` 🆕
* `ROLE_STAFF` vào `/` thấy: lịch hôm nay & 7 ngày tới của mình (FN-ADM-CAL-01), công việc chưa xong của mình (FN-ADM-STAFF-03), trang phục cần giao/nhận hôm nay (FN-ADM-ASSET-04). Không gọi `dashboard/stats`.

#### `FN-ADM-FIN-01: Ghi nhận Giao dịch Thu/Chi (Record Transaction)` ⚠️
* **Endpoint:** `POST /api/v1/admin/financials/transactions`
* **Quyền truy cập:** `ROLE_ADMIN`
* **Input Schema:**
  ```json
  {
    "type": "INCOME", // hoặc "EXPENSE"
    "amount": 2500000,
    "category": "Doanh thu HĐ", // Chi phí in ấn, Chi phí vận hành, v.v.
    "description": "Thanh toán cọc hợp đồng Lê Hoàng C",
    "contractId": "hd-uuid-...", // Nullable nếu là chi phí vận hành chung
    "supplierId": "uuid", // (v1.2.12) Nullable; chỉ cho phiếu chi
    "transactionDate": "2026-06-28"
  }
  ```
* **Validation:** `amount > 0`; `category` 1–100 ký tự; `description` 1–255 ký tự; `transactionDate` bắt buộc, không sau hôm nay (`400 BAD_REQUEST`).
* **Business Logic** (một transaction DB, khóa lạc quan trên `contracts.version`):
  1. Sinh mã `TRX-xxx`.
  2. Nếu gắn `contractId` và `type == INCOME`:
     * Hợp đồng `COMPLETED` hoặc `CANCELLED` → `409 CONTRACT_NOT_PAYABLE`.
     * `amount > remaining_amount` → `400 PAYMENT_EXCEEDS_REMAINING` (kèm số còn nợ).
     * Cộng vào `contracts.paid_amount`, `remaining_amount = total_amount − paid_amount` *(v1.1 — bản 1.0 ghi nhầm là `deposit_amount`)*.
     * Phân bổ vào các đợt thanh toán theo thứ tự (FN-ADM-FIN-02).
     * Chuyển trạng thái theo §1.6: `DRAFT → DEPOSITED`; nếu `remaining_amount = 0` → `COMPLETED` (*(v1.1)* chỉ khi đã bàn giao).
     * Tạo thông báo "Đã thu tiền" (khoản thu chưa tất toán) hoặc "Hợp đồng đã tất toán" (khoản thu cuối).
  3. `EXPENSE` có `contractId` (ví dụ chi in album cho HĐ) chỉ dùng để thống kê, không đổi công nợ.
* *(v1.2.12, CR-17)* `supplierId`: nhà cung cấp trong danh bạ của studio (FN-ADM-SUP-01), không có → `404`; gửi kèm phiếu thu (`INCOME`) → `400`. Chỉ để biết khoản chi trả cho ai; lãi từng hợp đồng và công nợ nhà cung cấp thuộc CR-11.
* **Output (201):** `{ id, code, transactionDate, description, type, amount, category, contractId, supplierId, supplierName }` (`supplierId`/`supplierName` *(v1.2.12)*, `null` nếu không gắn). *(v1.1)* thêm `voided`.

#### `FN-ADM-FIN-03: Sổ quỹ, Tổng hợp & Hủy phiếu` ⚠️
* `GET /api/v1/admin/financials/transactions?page&size&type&from&to&contractId&category` — phân trang *(v1.1)*, mặc định sắp xếp `transactionDate desc, code desc`.
* `GET /api/v1/admin/financials/summary` — tháng hiện tại: `{ periodLabel: "Tháng 10", totalIncome, totalExpense, netProfit }` (`netProfit = totalIncome − totalExpense`). *(v1.1)* nhận `from`, `to` và chỉ tính phiếu chưa hủy.
* *(v1.1)* `POST /api/v1/admin/financials/transactions/{id}/void` — body `{ "reason": "Nhập nhầm số tiền" }` (bắt buộc, 5–255 ký tự). Phiếu thu/chi **không bao giờ được sửa/xóa**: hủy phiếu đặt `voided_at`, `voided_by`, `void_reason`; nếu là `INCOME` gắn hợp đồng thì trừ lại `paid_amount`, cộng lại `remaining_amount`, phân bổ lại các đợt và lùi trạng thái hợp đồng nếu cần (`COMPLETED → IN_PROGRESS/DEPOSITED`, `DEPOSITED → DRAFT` khi `paid_amount = 0`). Hủy lần 2 → `409 TRANSACTION_ALREADY_VOIDED`. Muốn sửa: hủy rồi tạo phiếu mới.
* *(v1.1)* `GET /api/v1/admin/financials/export?from&to` — xuất CSV (UTF-8 BOM) cho kế toán.

#### `FN-ADM-FIN-02: Lịch thanh toán 3 đợt & Nhắc nợ` 🆕
* **Mục tiêu:** Hiện thực điều khoản thanh toán 30/50/20 trong hợp đồng thành dữ liệu theo dõi được, tự cảnh báo khi đến hạn/quá hạn.
* **Bảng `contract_installments`:** `id`, `contract_id`, `seq` (1..3), `label`, `percentage`, `amount`, `due_date`, `paid_amount`, `status` (`InstallmentStatus`).
* **Sinh tự động khi tạo hợp đồng** (FN-ADM-CONTR-02):
  | Đợt | Nhãn | Tỉ lệ | Hạn |
  | :--- | :--- | :--- | :--- |
  | 1 | Cọc khi ký hợp đồng | 30% | `contract_date` |
  | 2 | Thanh toán ngày chụp/ngày cưới | 50% | `eventDate` của hợp đồng |
  | 3 | Tất toán khi bàn giao album | 20% | `eventDate + delivery_days` (Cài đặt, mặc định 30) |
  * `amount` đợt 1, 2 = `round(total * %)`; đợt 3 = `total − đợt1 − đợt2`.
  * Tỉ lệ mặc định lấy từ Cài đặt studio (`payment_schedule`, mặc định `[30, 50, 20]`, tổng phải bằng 100).
* **Phân bổ tiền:** Mỗi phiếu thu gắn hợp đồng được phân bổ lần lượt vào đợt có `seq` nhỏ nhất chưa trả đủ (FIFO). Đợt trả đủ → `PAID`; trả một phần → `PARTIAL`.
* **Job nhắc nợ** chạy 08:00 hằng ngày (`Asia/Ho_Chi_Minh`, Spring `@Scheduled` + ShedLock để chỉ 1 instance chạy):
  1. Đợt `PENDING/PARTIAL` có `due_date = hôm nay + 3` → tạo thông báo "Sắp đến hạn thanh toán" cho Admin; nếu khách có Zalo và Cài đặt bật `zalo_payment_reminder` → gửi ZNS nhắc thanh toán kèm link trang hợp đồng (FN-PUB-CONTR-01).
  2. Đợt `PENDING/PARTIAL` có `due_date < hôm nay` → `OVERDUE` + thông báo "Quá hạn thanh toán" (mỗi đợt chỉ báo 1 lần/ngày, tối đa 3 lần).
  3. Hợp đồng `DEPOSITED` có lịch hẹn đầu tiên `event_date <= hôm nay` → `IN_PROGRESS` (§1.6).
* **Endpoints:**
  * `GET /api/v1/admin/contracts/{id}/installments` → danh sách đợt.
  * `PUT /api/v1/admin/contracts/{id}/installments` (`ROLE_ADMIN`) — điều chỉnh `dueDate`/`amount` các đợt chưa `PAID`; tổng `amount` phải bằng `total_amount`.
  * `GET /api/v1/admin/financials/receivables?status=OVERDUE|DUE_SOON` — danh sách công nợ cần thu (Dashboard hiển thị widget "Công nợ đến hạn").
* **Hợp đồng hủy:** các đợt chưa `PAID` → `CANCELLED`.

---

### MODULE 6: LỊCH TRÌNH STUDIO (SMART BOOKING CALENDAR)

#### `FN-ADM-CAL-01: Truy vấn Lịch trình Đa chế độ (Calendar Query)` ✅
* **Endpoint:** `GET /api/v1/admin/bookings/calendar?view={day|week|month}&date=2026-06-28&staffId={optional}`
* **Quyền truy cập:** `ROLE_ADMIN`, `ROLE_STAFF`
* **Business Rules:**
  * `date` mặc định hôm nay. `view` khác 3 giá trị trên → `400 BAD_REQUEST`.
  * Khoảng ngày: `day` = ngày đó; `week` = Thứ Hai → Chủ Nhật chứa `date`; `month` = cả tháng chứa `date`.
  * Trả về danh sách lịch hẹn trong khoảng, sắp xếp theo `date, time`. Client tự dựng lưới giờ 06:00–22:00 (view day/week) và chấm đỏ "có lịch" ở lịch tháng sidebar (gom theo `date`).
  * `ROLE_STAFF` chỉ thấy lịch được phân công cho chính mình (theo `staffId` trong JWT) **hoặc do chính mình tạo** (`created_by`), bỏ qua tham số `staffId`. Tài khoản Staff chưa gắn nhân sự chỉ thấy lịch do mình tạo *(v1.2.2)*. Mỗi lịch xuất hiện một lần.
  * Lịch `CANCELLED` mặc định ẩn; `includeCancelled=true` để hiển thị.
  * *(v1.1)* Mỗi phần tử có thêm `contractId` (khi bảng `bookings` có cột `contract_id`, FN-ADM-CRM-03). *(v1.2.8)* Thêm `contractNumber` (`null` nếu không thuộc hợp đồng); giao diện hiện mã này, bấm vào thì mở chi tiết hợp đồng.
  * *(v1.2.8)* **Mốc ngày cưới:** giao diện đánh dấu `eventDate` của mọi hợp đồng chưa hủy (lấy từ `GET /contracts`, mọi tài khoản studio đều xem được) bằng màu riêng, kể cả khi chưa xếp lịch hẹn nào.
* **Output Schema:**
  ```json
  {
    "success": true,
    "data": [
      {
        "id": "bk-uuid",
        "date": "2026-06-28",
        "time": "09:00",
        "clientName": "Lan & Hoàng",
        "phone": "0912999888",
        "type": "Chụp Pre-wedding",
        "packageName": "Gói Tiêu Chuẩn (Pre-wedding)",
        "venueAddress": "Studio Lumière chi nhánh 1",
        "status": "IN_PROGRESS",
        "assignedStaff": [
          { "id": "nv-uuid", "name": "Tuấn Photo", "role": "Thợ Chụp Chính" }
        ]
      }
    ]
  }
  ```

#### `FN-ADM-CAL-02: Tạo Lịch Hẹn & Phân Công Nhân Sự (Schedule Dispatch)` ✅
* **Endpoint:** `POST /api/v1/admin/bookings`
* **Input Schema:**
  ```json
  {
    "clientName": "Trang & Hiếu",
    "phone": "0912999888",
    "type": "Chụp Pre-wedding",
    "servicePackageId": "pkg-diamond-uuid",
    "contractId": null,
    "leadId": null,
    "eventDate": "2026-06-30",
    "eventTime": "08:00",
    "venueAddress": "Studio Lumière chi nhánh 1",
    "staffIds": ["nv-01-uuid", "nv-04-uuid"],
    "description": "Chụp gia tiên nhà gái, mang thêm đèn flash"
  }
  ```
* **Validation:** `description` *(v1.2.18, CR-33)* tùy chọn, ≤ 1000 ký tự, bỏ khoảng trắng hai đầu, trống → `null`; `clientName` 1–100 ký tự; `phone` rỗng hoặc đúng §1.1; `type` bắt buộc (gợi ý: *Chụp Pre-wedding*, *Thử váy cưới*, *Chụp phóng sự cưới*, *Lễ ăn hỏi*, *Ngày cưới*); `eventTime` dạng `HH:mm` 24h; `eventDate` không trước hôm nay; `servicePackageId`, `contractId`, `leadId` tùy chọn *(v1.1 thêm `contractId`, `leadId` — §FN-ADM-CRM-03)*.
* **Kiểm tra trùng lịch:**
  * Mọi `staffIds` phải tồn tại → nếu không `400 STAFF_NOT_FOUND`.
  * Nhân sự trùng khi đã được phân công một lịch khác (không `CANCELLED`) có cùng `eventDate` và `eventTime` → `409 STAFF_SCHEDULE_CONFLICT` kèm tên nhân sự bị trùng.
  * *(v1.1)* Chống race condition: khóa các dòng `staff_members` liên quan (`SELECT … FOR UPDATE`, theo thứ tự id) trước khi kiểm tra, để 2 request đồng thời không cùng lọt.
  * *(v1.1, tùy chọn)* Cài đặt `booking_slot_minutes` (mặc định null = so khớp giờ chính xác). Khi được đặt (ví dụ 120), trùng lịch khi khoảng `[time, time + slot)` giao nhau.
* **Kết quả:** *(v1.2.4)* người tạo có `BOOKING_APPROVE` → `status = CONFIRMED` (duyệt sẵn), thông báo chung "Lịch hẹn mới 📅"; không có → `status = UPCOMING`, thông báo riêng "Lịch hẹn chờ duyệt ⏳" cho mọi tài khoản đang hoạt động có quyền duyệt. Lưu `created_by` = tài khoản tạo *(v1.2.2, migration V20; lịch cũ để `null`)*. Trả 201 + `BookingDto` (thêm `createdById: "uuid|null"`, và `description` *(v1.2.18)*). Thông báo lịch hẹn mới, chờ duyệt và đã duyệt ghi thêm "Việc cần làm: {description}" ở cuối (thông báo từ chối, hủy thì không, để lý do không bị cắt); nội dung thông báo dài hơn 500 ký tự được cắt, kết thúc bằng "…". `eventDate` trước hôm nay → `400 BAD_REQUEST`.

#### `FN-ADM-CAL-03: Sửa / Hủy Lịch Hẹn` 🆕
* `PUT /api/v1/admin/bookings/{id}` (`ROLE_ADMIN`) — body như FN-ADM-CAL-02. Chạy lại kiểm tra trùng lịch **loại trừ chính lịch này**. Lịch `COMPLETED`/`CANCELLED` → `409 INVALID_STATUS_TRANSITION`.
* `POST /api/v1/admin/bookings/{id}/cancel` (`ROLE_ADMIN`) — `{ "reason": "Khách dời ngày cưới" }` (bắt buộc). Chuyển `CANCELLED`, đồng thời hủy các giữ lịch trang phục `CONFIRMED` gắn với lịch này (FN-ADM-ASSET-01) và báo cho nhân sự được phân công.
* `GET /api/v1/admin/bookings/{id}` — chi tiết, kèm danh sách trang phục đã giữ cho lịch này.

#### `FN-ADM-CAL-04: Cập nhật trạng thái thực hiện` ✅
* `PATCH /api/v1/admin/bookings/{id}/status` — `{ "status": "CONFIRMED|IN_PROGRESS|COMPLETED" }`, theo §1.6. Giá trị khác (`UPCOMING`, `CANCELLED` — hủy dùng FN-ADM-CAL-03) → `400 BAD_REQUEST` kèm lỗi trường `status`; lịch không tồn tại → `404`. Trả `BookingDto` đã cập nhật.
* *(v1.2.2)* Lịch đang `UPCOMING` (chờ duyệt) chỉ người có `BOOKING_APPROVE` *(v1.2.3)* chuyển được: người khác chuyển sang bất kỳ trạng thái nào → `403 FORBIDDEN` "Lịch hẹn đang chờ duyệt". Duyệt (đưa lịch ra khỏi `UPCOMING`) gửi thông báo riêng "Lịch hẹn đã duyệt ✅" cho người tạo và người được phân công *(v1.2.4)*.
* Không có `BOOKING_APPROVE` thì chỉ cập nhật lịch mình được phân công (nếu không → `403 FORBIDDEN`). Dùng trên điện thoại tại buổi chụp (UI tối giản, nút lớn).
* Lịch đầu tiên của hợp đồng chuyển `IN_PROGRESS` → hợp đồng `DEPOSITED → IN_PROGRESS`.

#### `FN-ADM-CAL-05: Từ chối lịch đang chờ duyệt` ✅ *(v1.2.4)*
* `POST /api/v1/admin/bookings/{id}/reject` — `{ "reason": "Trùng lịch quay của team" }`, quyền `BOOKING_APPROVE`. `reason` bắt buộc, 1–200 ký tự.
* Chỉ từ chối được lịch `UPCOMING`; trạng thái khác → `409 INVALID_STATUS_TRANSITION`. Lịch không tồn tại → `404`.
* Lịch → `CANCELLED`, hủy các giữ lịch trang phục `CONFIRMED` gắn với lịch này, gửi thông báo riêng "Lịch hẹn bị từ chối ❌" kèm lý do cho người tạo và người được phân công. Trả `BookingDto`. Lý do chỉ nằm trong thông báo, không lưu ở lịch.
* Duyệt và từ chối khóa dòng lịch hẹn: hai người bấm cùng lúc thì người sau nhận `409`.

---

### MODULE 7: CRM & MÔ-ĐUN XUẤT HỢP ĐỒNG ĐIỆN TỬ (CONTRACT ENGINE)

#### `FN-ADM-CRM-01: Quản lý Phễu Khách hàng (Pipeline Kanban)` ✅
* **Endpoint:** `GET /api/v1/admin/crm/pipeline` — trả danh sách khách (mới nhất trước); client gom theo `stage` thành 5 cột Kanban:
  1. `NEW_LEAD`: Khách mới hỏi báo giá.
  2. `IN_CONSULTATION`: Đang tư vấn gói dịch vụ.
  3. `AWAITING_DEPOSIT`: Đã chốt gói, chờ chuyển khoản cọc.
  4. `IN_PROGRESS`: Hợp đồng đang thực hiện (đang chụp, sửa ảnh).
  5. `COMPLETED`: Đã bàn giao toàn bộ sản phẩm và tất toán.
  * Không trả khách `LOST` (xem §1.6) trừ khi `?includeLost=true`.
* **Item:** `{ id, name, phone, hasZalo, interest, stage, createdAt, eventDate, assigneeId, assigneeName, contract, contractCount }`. `eventDate` *(v1.2.5)* = ngày cưới sắp tới gần nhất trong các hợp đồng chưa hủy của khách, không còn thì ngày đã qua gần nhất, `null` nếu không có. *(v1.2.11, CR-25)* `assigneeId`/`assigneeName`: nhân sự phụ trách, `null` = chưa giao. `contract` = hợp đồng chính `{ id, contractNumber, status, totalAmount, paidAmount, eventDate }` (hợp đồng cho ra `eventDate`; không có ngày thì hợp đồng mới nhất; không tính hợp đồng đã hủy; `null` nếu không có), `contractCount` = số hợp đồng chưa hủy. Thẻ hiện tên người phụ trách, mã HĐ (bấm mở chi tiết hợp đồng), "Đã trả N%" hoặc "Đã trả đủ" và đếm ngược. Bộ lọc trên trang: tất cả / "Khách của tôi" (người phụ trách = hồ sơ nhân sự của tài khoản) / chưa giao / từng nhân sự. Mọi tài khoản thấy toàn bộ pipeline (chủ dự án chốt 18/12/2026).
* **Tạo khách:** `POST /api/v1/admin/crm/customers` — `{ "name", "phone", "hasZalo", "interest" }`; `name` 1–100, `phone` §1.1, `interest` ≤ 200. Mặc định `stage = NEW_LEAD`; *(v1.2.11)* người phụ trách = hồ sơ nhân sự của người tạo (`null` nếu tài khoản không gắn hồ sơ). *(v1.1)* SĐT đã thuộc một khách chưa `COMPLETED/LOST` → trả `409 CONFLICT` kèm `data.existingId` để UI mở khách cũ thay vì tạo trùng.
* **Cập nhật giai đoạn:** `PATCH /api/v1/admin/crm/customers/{id}/stage` với body `{ "stage": "AWAITING_DEPOSIT" }` — theo quy tắc §1.6: chuyển sang `IN_PROGRESS`/`COMPLETED` khi khách chưa có hợp đồng nào (không tính hợp đồng `CANCELLED`) → `409 INVALID_STATUS_TRANSITION`. *(v1.2.17, CR-35)* Khách đã có người phụ trách mà người gọi không phải người đó và không có `CUSTOMER_ASSIGN` (Quản lý luôn có) → `403 FORBIDDEN` *"Khách này do {tên} phụ trách"*; khách chưa có người phụ trách thì ai có `CUSTOMER_MANAGE` cũng đổi được. Khách có hợp đồng `DEPOSITED`/`IN_PROGRESS`/`COMPLETED` chuyển về `NEW_LEAD`/`IN_CONSULTATION`/`AWAITING_DEPOSIT` → `409 INVALID_STATUS_TRANSITION` *"Khách đã đặt cọc, không chuyển về giai đoạn trước khi cọc được"*, kể cả Quản lý (muốn lùi thì hủy hợp đồng). Kanban không cho kéo thẻ khách của người khác (rê chuột hiện tên người phụ trách).
* **Danh sách dạng bảng** *(v1.1)*: `GET /api/v1/admin/crm/customers?page&size&stage&q` — phân trang (§1.2).

#### `FN-ADM-CRM-02: Hồ sơ khách hàng (Slide-over) & Lịch sử liên hệ` ✅ *(v1.2.11, CR-25; xóa khách vẫn v1.1)*
* `GET /api/v1/admin/crm/customers/{id}` → `{ ...item FN-ADM-CRM-01, contracts: [...], bookings: [...], activities: [...] }`. `contracts[]` như `contract` của item, mọi hợp đồng kể cả đã hủy, mới nhất trước. `bookings[]`: lịch hẹn gắn khách (`leadId`) hoặc gắn một hợp đồng của khách, theo ngày giờ, phần tử như FN-ADM-CAL-01; không có `BOOKING_VIEW_ALL` thì chỉ lịch được phân công hoặc do mình tạo (như FN-ADM-CONTR-02). `activities[]` = `{ id, channel, content, actorName, createdAt }`, mới nhất trước. Không có tổng thanh toán riêng: mỗi hợp đồng đã có `totalAmount`, `paidAmount`.
* `PUT /api/v1/admin/crm/customers/{id}` (`CUSTOMER_MANAGE`) — `{ name, phone, hasZalo, interest }`, kiểm tra như khi tạo. Không đổi hợp đồng đã ký.
* `PATCH /api/v1/admin/crm/customers/{id}/assignee` (`CUSTOMER_ASSIGN`) — `{ "assigneeId": "uuid" | null }`; nhân sự không có → `404`. Người được giao (tài khoản gắn hồ sơ đó, trừ chính người giao) nhận thông báo riêng "Bạn được giao khách 👤" kèm SĐT, nhu cầu và ngày cưới. Đây là bước "giao khách cho team" (Sale → Leader): làm được ở mọi giai đoạn.
* *(v1.1)* `DELETE /api/v1/admin/crm/customers/{id}` (`ROLE_ADMIN`) — chỉ khi chưa có hợp đồng, nếu không `409 LEAD_HAS_CONTRACT`.
* `POST /api/v1/admin/crm/customers/{id}/activities` (`CUSTOMER_MANAGE`) — ghi chú liên hệ `{ "channel": "CALL|ZALO|MEETING|NOTE", "content": "Khách hẹn thứ 7 qua xem váy" }`, `content` 1–500 ký tự; lưu người ghi và thời điểm. Bảng `lead_activities` (V27).
* Hệ thống tự ghi activity `SYSTEM` khi tạo khách, chuyển giai đoạn (kéo tay hoặc tự đồng bộ từ hợp đồng, §FN-ADM-CRM-03) và đổi người phụ trách. Sự kiện của từng hợp đồng nằm ở lịch sử hợp đồng (FN-ADM-CONTR-02), không chép sang đây.
* Giao diện: bấm vào thẻ khách mở bảng trượt: thông tin (sửa được), người phụ trách ("Giao cho"), hợp đồng (bấm mở chi tiết), lịch hẹn, ô ghi chú liên hệ và dòng thời gian. Nút "Tạo hợp đồng" (điền sẵn tên và SĐT; hợp đồng gắn khách theo SĐT như hiện nay) và "Đặt lịch" (điền sẵn khách, gửi `leadId`).

#### `FN-ADM-CRM-03: Hành trình khách hàng liền mạch (Customer Journey)` 🆕
Liên kết các bước bằng khóa ngoại thay vì so khớp số điện thoại:
```mermaid
flowchart LR
    L1["Lead NEW_LEAD"] --> L2["IN_CONSULTATION"] --> L3["AWAITING_DEPOSIT<br/>(đã chọn gói)"]
    L3 -->|"Nút 'Tạo hợp đồng' trên thẻ khách<br/>POST /contracts {leadId}"| C1["Hợp đồng DRAFT<br/>+ 3 đợt thanh toán"]
    C1 -->|"Thu cọc (FIN-01)"| C2["DEPOSITED<br/>Lead → IN_PROGRESS"]
    C2 -->|"Nút 'Đặt lịch' từ hợp đồng<br/>POST /bookings {contractId}"| B["Lịch hẹn + giữ trang phục"]
    B -->|"Ngày sự kiện"| C3["IN_PROGRESS"]
    C3 -->|"Thu đủ + Xác nhận bàn giao"| C4["COMPLETED<br/>Lead → COMPLETED"]
```
* `POST /contracts` nhận `leadId` (ưu tiên); chỉ khi không có `leadId` mới tìm khách theo SĐT (hành vi hiện tại), và nếu không có thì tự tạo khách mới để mọi hợp đồng đều có khách hàng.
* Hợp đồng nhận cọc (`DEPOSITED`) → khách ở giai đoạn trước `IN_PROGRESS` chuyển sang `IN_PROGRESS` *(v1.1.3 — hợp đồng nháp `DRAFT` chưa có hiệu lực nên không đổi giai đoạn khách; tạo hợp đồng kèm `depositAmount > 0` thì chuyển ngay)*. Hợp đồng `COMPLETED` và khách không còn hợp đồng nào đang hiệu lực (`DEPOSITED`/`IN_PROGRESS`; hợp đồng nháp bị bỏ dở không tính) → khách `COMPLETED`. Hợp đồng `CANCELLED` *(v1.2.7)*: khách còn hợp đồng `DRAFT`/`DEPOSITED`/`IN_PROGRESS` → giữ nguyên; chỉ còn hợp đồng `COMPLETED` → `COMPLETED`; không còn hợp đồng nào khác → `LOST`.
* Lịch hẹn tạo từ hợp đồng tự điền `clientName`, `phone`. *(v1.2.6)* `servicePackageId` phải là một gói của hợp đồng (nếu không `400 BAD_REQUEST`, trường `servicePackageId`); bỏ trống thì lấy gói duy nhất của hợp đồng, hợp đồng nhiều gói thì để trống.
* Trên UI: thẻ Kanban hiển thị huy hiệu tình trạng thanh toán; hồ sơ khách có các nút hành động theo giai đoạn ("Tạo hợp đồng", "Ghi thu", "Đặt lịch", "Gửi Zalo").

#### `FN-ADM-CONTR-02: Tạo, Sửa, Hủy & Bàn giao Hợp đồng` ⚠️
* **Danh sách:** `GET /api/v1/admin/contracts` — mới nhất trước. Item: `{ id, contractNumber, customerName, phone, hasZalo, items, totalAmount, paidAmount, remainingAmount, contractDate, eventDate, customerAddress, status, notes, deliveredAt, assigneeName }` (`eventDate`, `customerAddress` là `null` với hợp đồng có trước v1.2.5). `assigneeName` *(v1.2.16, CR-32)* = tên người phụ trách khách của hợp đồng (FN-ADM-CRM-01), `null` khi chưa giao; chỉ đọc, đổi ở hồ sơ khách; tab Thông tin của hợp đồng hiện dòng "Người phụ trách" ("Chưa giao" khi `null`). `items[]` *(v1.2.6)* = `{ servicePackageId, packageName, features[], unitPrice, discountPercent, amount }` (`discountPercent`, `amount` *(v1.2.19, CR-29)*), tên và quyền lợi như lúc ký; danh sách hiện gói đầu tiên kèm "+2 gói". Giao diện hiện "Còn 23 ngày" / "Hôm nay" / "Đã cưới" và lọc "Cưới trong 30 ngày tới". *(v1.1)* phân trang + lọc `?page&size&status&paymentStatus&q`; item thêm `paymentStatus`.
* **Tạo** (`ROLE_ADMIN`): `POST /api/v1/admin/contracts`
  ```json
  {
    "leadId": "uuid|null",
    "customerName": "Lê Hoàng C",
    "phone": "0901112222",
    "customerAddress": "45 Lê Lợi, Q1, TP.HCM",
    "hasZalo": true,
    "items": [
      { "servicePackageId": "uuid", "unitPrice": 25000000 },
      { "servicePackageId": "uuid", "unitPrice": 20000000, "discountPercent": 15 }
    ],
    "depositAmount": 13500000,
    "eventDate": "2026-11-15",
    "notes": "Tặng thêm 1 album mini"
  }
  ```
  * `customerName` 1–100; `phone` §1.1; `items` *(v1.2.6)* 1–20 dòng, mỗi dòng `servicePackageId` bắt buộc và `unitPrice ≥ 0` là số nguyên VND (giao diện điền sẵn giá gói, sửa được để giảm giá); `discountPercent` *(v1.2.19, CR-29)* tùy chọn, số nguyên 0–100 (bỏ trống = 0), chỉ giảm dòng đó: `amount = unitPrice × (100 − discountPercent) / 100`, làm tròn nửa lên đến đồng (VD 10.650.001 giảm 15% → 9.052.501đ); một dòng giảm 100% được nếu tổng còn > 0; `totalAmount` = tổng `amount`, backend tự tính và phải > 0 (nếu không `400 BAD_REQUEST`); `notes` ≤ 1000; `depositAmount ≥ 0` và `≤ totalAmount` (nếu không `400 DEPOSIT_EXCEEDS_TOTAL`); `hasZalo` mặc định lấy từ khách hàng CRM.
  * *(v1.2.5)* `customerAddress` (bắt buộc, ≤ 255 — in vào Bên A), `eventDate` (bắt buộc, không trước hôm nay, nếu không `400 BAD_REQUEST`): ngày cưới, hoặc ngày sử dụng đồ với hợp đồng chỉ thuê đồ.
  * *(v1.1)* `leadId` (tùy chọn).
  * Logic: sinh `HD-xxx`, `contract_date = hôm nay`, chụp tên và quyền lợi từng gói vào `contract_items` tại thời điểm ký (đổi tên gói sau này không ảnh hưởng hợp đồng cũ), sinh 3 đợt thanh toán (FN-ADM-FIN-02); nếu `depositAmount > 0` tự ghi phiếu thu cọc qua FN-ADM-FIN-01 (→ `DEPOSITED`); đồng bộ khách (FN-ADM-CRM-03); tạo thông báo.
* **Chi tiết** ✅ *(v1.2.7)*: `GET /api/v1/admin/contracts/{id}` (mọi tài khoản studio) → `{ contract, version, acceptedAt, shareExpiresAt, payments[], history[], bookings[] }`.
  * `contract` như item của danh sách; `version` gửi lại khi sửa/hủy; `acceptedAt` = lúc khách bấm đồng ý, `shareExpiresAt` = hạn link công khai (`null` nếu chưa gửi hoặc đã thu hồi).
  * `payments[]` = `{ code, transactionDate, type, amount, description, recordedBy }`, mới nhất trước: phiếu `INCOME` và phiếu `EXPENSE` danh mục "Hoàn tiền HĐ" của hợp đồng (không gồm chi phí khác). `recordedBy` là tên người ghi, `null` với phiếu trước v1.2.7.
  * `history[]` = `{ at, actorName, description }`, mới nhất trước (bảng `contract_events`): tạo, sửa (nội dung cũ → mới), thu tiền, khách đồng ý, bàn giao, hủy. `actorName` là `null` khi do khách.
  * `bookings[]` *(v1.2.8)*: các buổi của hợp đồng, kể cả đã hủy, theo `date, time`; phần tử như FN-ADM-CAL-01. Không có `BOOKING_VIEW_ALL` thì chỉ gồm lịch được phân công hoặc do mình tạo, như trên lịch.
  * Giao diện: bấm vào hợp đồng mở bảng trượt gồm các tab Thông tin, Lịch trình, Thanh toán, Lịch sử. Tab Lịch trình *(v1.2.8)*: dòng đầu là ngày cưới ("Ngày chính", kèm đếm ngược), rồi các buổi; nút "Thêm buổi" (`BOOKING_CREATE`, hợp đồng chưa đóng) mở form FN-ADM-CAL-02 điền sẵn hợp đồng và khách; loại "Ngày Cưới" gợi ý ngày cưới của hợp đồng.
* **Sửa** ✅ *(v1.2.7)*: `PUT /api/v1/admin/contracts/{id}` (`CONTRACT_UPDATE`) — `{ version, customerName, phone, customerAddress, eventDate, items, notes, refundAmount }`, kiểm tra như khi tạo, trừ `eventDate` được ở quá khứ (để sửa ngày ghi sai).
  * Hợp đồng `COMPLETED`/`CANCELLED` → `409 CONTRACT_LOCKED`. `version` khác bản hiện tại (người khác vừa sửa hoặc vừa thu tiền) → `409 CONCURRENT_MODIFICATION`.
  * Dòng có `servicePackageId` đã có trong hợp đồng giữ nguyên tên và quyền lợi lúc ký; dòng mới chụp theo gói hiện tại. Dòng cũ không gắn gói (`servicePackageId = null`) giữ được bằng cách gửi lại `null`. Tính lại `totalAmount`, `remainingAmount`.
  * Tổng mới thấp hơn số đã trả: `refundAmount` phải bằng đúng phần dư, nếu không `409 REFUND_NOT_CONFIRMED` (thông điệp kèm số tiền). Đúng thì tự ghi phiếu `EXPENSE` "Hoàn tiền HĐ" và trừ vào `paid_amount`.
  * Nội dung có thay đổi: ghi một dòng lịch sử, thu hồi link công khai (để trang khách đang mở không đồng ý nhầm bản mới chưa xem) và xóa dấu đồng ý nếu có; giao diện nhắc gửi lại link. Không thay đổi gì thì không ghi. Không đổi gói của các lịch hẹn đã đặt.
* **Ghi thu** ✅ *(v1.2.7)*: `POST /api/v1/admin/contracts/{id}/payments` (`CONTRACT_PAYMENT`) — `{ amount, transactionDate, description }`; ghi phiếu `INCOME` danh mục "Doanh thu HĐ" với cùng quy tắc và mã lỗi như FN-ADM-FIN-01. Trả hợp đồng đã cập nhật (201).
* **Hủy** ✅ *(v1.2.7)*: `POST /api/v1/admin/contracts/{id}/cancel` (`CONTRACT_CANCEL`) — `{ "version": 3, "reason": "...", "refundAmount": 0 }`. `reason` bắt buộc, ≤ 200; `version` như khi sửa.
  * `refundAmount` từ 0 đến `paid_amount`, lớn hơn → `400 REFUND_EXCEEDS_PAID`; nếu > 0 tự ghi phiếu `EXPENSE` danh mục "Hoàn tiền HĐ" và trừ vào `paid_amount`. `remaining_amount` về 0, vì khách không còn nợ.
  * Hủy các lịch hẹn `UPCOMING`/`CONFIRMED` từ hôm nay trở đi và giữ lịch đồ chưa giao của chúng và của hợp đồng *(v1.2.9)*, báo cho người tạo và người được phân công; thu hồi link công khai; cập nhật giai đoạn khách (FN-ADM-CRM-03). Lịch đang diễn ra giữ nguyên.
  * `COMPLETED`/`CANCELLED` → `409 INVALID_STATUS_TRANSITION`. Hợp đồng đã hủy không ghi thu, không đặt lịch, không gửi link được.
* **Xác nhận bàn giao** *(v1.1)*: `POST /api/v1/admin/contracts/{id}/deliver` — ghi `delivered_at`. Áp dụng cho hợp đồng `DEPOSITED` hoặc `IN_PROGRESS` chưa bàn giao (hợp đồng chỉ cho thuê, không có lịch hẹn, bàn giao thẳng từ `DEPOSITED`); `DRAFT`/`COMPLETED`/đã bàn giao → `409 INVALID_STATUS_TRANSITION`. Nếu `remaining_amount = 0` → `COMPLETED`; nếu còn nợ: vẫn ghi nhận bàn giao, hợp đồng giữ trạng thái và đợt 3 có hạn = hôm nay (cảnh báo trên UI "Đã giao nhưng còn nợ X đ"). Trả `409 CONTRACT_NOT_PAID` chỉ khi Cài đặt `require_full_payment_before_delivery = true`.

#### `FN-ADM-CONTR-01: Xuất Bản Hợp Đồng A4 (A4 Contract Export & Sharing)` ⚠️
* **Mục tiêu:** Tạo văn bản hợp đồng pháp lý đầy đủ, hỗ trợ xuất PDF và chia sẻ qua Zalo.
* **Endpoint 1:** `GET /api/v1/admin/contracts/{id}/preview-html` (`text/html`, dùng để render xem trước trong modal; mọi dữ liệu người dùng nhập phải được escape HTML).
* **Endpoint 2:** `GET /api/v1/admin/contracts/{id}/export-pdf` (Trả về file nhị phân `application/pdf` chuẩn kích thước A4: 210mm x 297mm, tên file `HD-xxx.pdf`, font nhúng hỗ trợ tiếng Việt). *(v1.2.19, CR-29)* Dòng có giảm giá in "10.000.000đ −15% = 8.500.000đ"; lịch sử hợp đồng ghi đổi gói cùng cách viết đó. *(v1.1)* PDF của hợp đồng không còn `DRAFT` được lưu MinIO (bucket `contracts`, key `{contractNumber}-v{version}.pdf`) và tái sử dụng; render lại khi hợp đồng thay đổi.
* **Endpoint 3:** ✅ `POST /api/v1/admin/contracts/{id}/share-zalo` (`ROLE_ADMIN`, `ROLE_STAFF`) — gửi ZNS từ **Zalo OA riêng của studio** (FN-ADM-SET-02; cách đăng ký: `docs/setup/zalo-oa-zns.md`). Nút "Nhắn Zalo" (`https://zalo.me/{sđt}`, nhân viên tự gửi PDF) vẫn giữ làm phương án dự phòng.
  * Body (tùy chọn): `{ "phoneNumber": "0901112222" }` — mặc định SĐT trên hợp đồng; nếu có phải đúng §1.1.
  * Không truyền `phoneNumber` và hợp đồng `hasZalo = false` → `400 ZALO_NOT_AVAILABLE`. Studio chưa nhập đủ cấu hình OA → `400 ZALO_OA_NOT_CONFIGURED`.
  * Logic: sinh link công khai mới (FN-PUB-CONTR-01, hạn 30 ngày; link cũ của hợp đồng ngừng hoạt động vì DB chỉ giữ hash), lấy access token OA (mục dưới), gọi `POST https://business.openapi.zalo.me/message/template` với `phone` dạng `84xxxxxxxxx`, `template_id` của studio, `tracking_id` = số HĐ không dấu + mili-giây, `template_data` = `{ customer_name, contract_number, total_amount (số nguyên VND), contract_url }`. Zalo từ chối (`error ≠ 0`) hoặc không kết nối được → `502 ZALO_SEND_FAILED` (kèm mã Zalo). Zalo từ chối rõ ràng → giữ link cũ (link mới không được lưu); không nhận được câu trả lời (timeout, lỗi HTTP) → **giữ link mới**, vì tin có thể đã tới khách.
  * **Access token OA:** lưu trong `studio_settings`, dùng lại tới 10 phút trước khi hết hạn (Zalo cấp ~25 giờ). Hết hạn → `POST https://oauth.zaloapp.com/v4/oa/access_token` (header `secret_key`, form `refresh_token`, `app_id`, `grant_type=refresh_token`). Refresh token chỉ dùng được một lần nên token mới được lưu trong **transaction riêng, khóa dòng cài đặt** — vẫn giữ dù gửi tin thất bại. Làm mới thất bại → `502 ZALO_OA_AUTH_FAILED` (Quản lý nhập refresh token mới). Zalo trả `-124` (access token không hợp lệ) → bỏ token đang lưu để lần sau làm mới.
  * Output (200): `{ sentTo: "0901***222", publicUrl, shareExpiresAt }`.
  * *(v1.2, chưa làm)* Ghi activity "Đã gửi Zalo" vào hồ sơ khách (cùng FN-ADM-CRM-02); gửi kèm thông tin chuyển khoản trong tin.
* **Các điều khoản bắt buộc trong Hợp đồng:**
  1. Đại diện Bên A (Họ tên, SĐT; *(v1.2.5)* Địa chỉ khách hàng từ `contracts.customer_address`, bỏ qua nếu trống).
  2. Đại diện Bên B (Tên studio, Địa chỉ, Mã số thuế, Đại diện pháp luật, Thông tin ngân hàng — lấy từ Cài đặt studio, FN-ADM-SET-01).
  3. Nội dung công việc và quy cách bàn giao (Số file chụp, thông số album photobook, makeup) — *(v1.2.6)* bảng liệt kê từng gói: tên, danh sách quyền lợi (`features`) và thành tiền. *(v1.2.2)* Danh sách này được chụp lại vào hợp đồng khi tạo (`contract_items.features`), nên sửa gói sau này không làm đổi hợp đồng cũ, bản in, PDF hay trang công khai.
  4. Điều khoản thanh toán 3 đợt — hiện tính số tiền theo tỉ lệ cố định trên tổng giá trị; *(v1.1)* **in đúng số tiền và hạn của từng đợt** từ `contract_installments`:
     * Đợt 1: Cọc 30% khi ký hợp đồng.
     * Đợt 2: Thanh toán 50% vào ngày chụp ảnh/ngày cưới.
     * Đợt 3: Thanh toán 20% còn lại khi nhận toàn bộ album và ảnh gốc hoàn thiện.
  5. Ghi chú riêng (`notes`), khu vực chữ ký hai bên.

#### `FN-PUB-CONTR-01: Trang hợp đồng công khai cho khách (Zalo link)` ⚠️
* **Mục tiêu:** Link trong tin Zalo mở được trên điện thoại khách mà không cần tài khoản, không lộ dữ liệu khách khác.
* **Token:** Mỗi lần chia sẻ sinh `public_token` ngẫu nhiên 32 byte (base64url, lưu **hash SHA-256** ở `contracts.public_token_hash`) và `share_expires_at = now + 30 ngày`; chia sẻ lại thay token (link cũ hết hiệu lực, vì không khôi phục được token từ hash). Link: `${PUBLIC_BASE_URL}/c/{token}` (route SPA công khai; production đặt `PUBLIC_BASE_URL=https://${DOMAIN}`).
* **Endpoints (Public, rate-limit 30 request/phút/IP):**
  * `GET /api/v1/public/contracts/{token}` → `{ contractNumber, studio: { name, address, bankInfo, logo }, customerName, phone, items: [{ packageName, features[], unitPrice, discountPercent, amount }], totalAmount, paidAmount, remainingAmount, installments[], eventDate, status, acceptedAt, sessions[] }`. **Không** trả SĐT đầy đủ (`phone` đã che `0901***222`), không trả id hay ghi chú nội bộ. `installments[]` = `{ label, percent, amount }`, hiện chia cố định 30/50/20 trên tổng như bản PDF, tới khi có `contract_installments` (FN-ADM-FIN-02). `eventDate` = ngày cưới của hợp đồng *(v1.2.5)*; hợp đồng cũ chưa có thì lấy ngày lịch hẹn sớm nhất chưa hủy (null nếu chưa có).
    * *(v1.2.10, CR-18)* `sessions[]` = `{ date, time ("HH:mm"), type, address, status }`: các lịch hẹn của hợp đồng trừ `CANCELLED`, theo ngày rồi giờ. **Không** trả nhân sự, ghi chú hay id. Trang hiện ngày cưới kèm đếm ngược ("Còn N ngày" / "Hôm nay" / "Đã cưới"), danh sách buổi, và trạng thái từng đợt: số đã trả lấp các đợt theo thứ tự → *Đã trả* / *Trả một phần* / *Chưa trả* (chưa có hạn từng đợt tới FN-ADM-FIN-02). Lịch đổi thì khách tải lại trang là thấy; link chỉ cần gửi lại khi hết hạn hoặc bị thu hồi.
  * `GET /api/v1/public/contracts/{token}/pdf` → PDF như Endpoint 2.
  * `POST /api/v1/public/contracts/{token}/accept` → khách bấm "Tôi đã đọc và đồng ý": lưu `accepted_at`, IP (gateway ghi đè `X-Forwarded-For` bằng IP thật), user-agent; thông báo cho studio. Chỉ ghi lần đầu; bấm lại trả 200 với `acceptedAt` cũ.
* Token hết hạn, sai hoặc hợp đồng đã hủy → `410 SHARE_LINK_EXPIRED` (trang hiển thị "Link đã hết hạn, vui lòng liên hệ studio").
* `POST /api/v1/admin/contracts/{id}/revoke-link` (`ROLE_ADMIN`) — thu hồi link; chia sẻ lại sẽ sinh token mới.
* Trang hiển thị `bankInfo` và nội dung chuyển khoản `HD-xxx`. *(v1.2, chưa làm)* mã **VietQR** cho số tiền của đợt kế tiếp, sinh phía client từ `bankAccount` có cấu trúc (FN-ADM-SET-01).

---

### MODULE 8: KHO TRANG PHỤC & BỘ ĐỆM BẢO DƯỠNG (WARDROBE & MAINTENANCE BUFFER)

#### `FN-ADM-ASSET-01: Quản lý Thuê Váy/Vest & Tự động khóa bộ đệm giặt hấp` ⚠️
* **Mục tiêu:** Tránh trường hợp 2 khách hàng thuê cùng 1 chiếc váy cưới vào các ngày sát nhau mà không kịp giặt ủi, phục hồi form dáng.
* **Endpoint:** `POST /api/v1/admin/assets/booking` — `ROLE_ADMIN`, `ROLE_STAFF`.
* **Input Schema:**
  ```json
  {
    "assetId": "VAY-001",
    "rentalStartDate": "2026-10-12",
    "rentalEndDate": "2026-10-14",
    "bookingId": "bk-uuid-..."
  }
  ```
  * `assetId` nhận UUID **hoặc** mã sản phẩm. `rentalEndDate ≥ rentalStartDate` (nếu không `400 BAD_REQUEST`). `bookingId` tùy chọn nhưng UI luôn gửi khi đặt từ lịch hẹn.
* **Thuật toán kiểm tra Bộ đệm bảo dưỡng (Maintenance Buffer Algorithm) — kiểm tra hai chiều** *(v1.1)*:
  1. Khóa dòng tài sản (`SELECT … FOR UPDATE`) để các yêu cầu đồng thời trên cùng món đồ chạy tuần tự.
  2. Lấy `maintenance_buffer_days` của tài sản (0–30, ví dụ Váy Cưới cao cấp là 3 ngày).
  3. Tính khoảng khóa của lượt thuê mới và **lưu lại** vào `asset_reservations.lock_end_date`:
     * `LockStartDate = rentalStartDate`
     * `LockEndDate = rentalEndDate + maintenance_buffer_days` (ví dụ khóa đến hết ngày 17/10/2026).
  4. Trùng lịch khi khoảng khóa mới giao với **khoảng khóa** (không phải khoảng thuê) của lượt thuê đang hiệu lực:
     ```sql
     SELECT * FROM asset_reservations
     WHERE asset_id = :assetId
       AND status <> 'CANCELLED'
       AND start_date <= :lockEndDate
       AND lock_end_date >= :lockStartDate
     ORDER BY lock_end_date DESC;
     ```
     So với bản 1.0 (`end_date >= :lockStartDate`), điều kiện này chặn cả 2 chiều: (a) lượt mới bắt đầu trong thời gian giặt hấp của lượt trước, **và** (b) lượt mới kết thúc quá sát lượt sau đến mức thời gian giặt hấp của chính nó lấn vào lượt sau.
  5. Có bản ghi → `409 ASSET_NOT_AVAILABLE` với ngày bận lớn nhất: *"Trang phục VAY-001 đang vướng lịch bảo dưỡng giặt hấp đến ngày 17/10/2026, vui lòng chọn ngày khác hoặc trang phục khác."*
  6. Hợp lệ → ghi bản ghi `CONFIRMED`, hoặc `PENDING` khi người gọi không có `ASSET_APPROVE`; trả `201` phần tử như FN-ADM-ASSET-03.
  7. *(v1.2.9)* Món đang ngưng dùng (hỏng) → `409 ASSET_NOT_AVAILABLE`.
* **Trạng thái hiển thị của tài sản** (dẫn xuất, không lưu): hôm nay nằm trong `[start, end]` của một lượt hiệu lực → `IN_USE`; trong `(end, lock_end]` → `MAINTENANCE`; *(v1.2.9)* đã giao mà chưa trả → `IN_USE` kể cả quá ngày, đã trả → `MAINTENANCE` ngay từ ngày trả nếu có ngày giặt hấp; còn lại → trạng thái thủ công (`AVAILABLE` hoặc `MAINTENANCE` khi Admin đánh dấu hỏng/sửa). `nextBookingDate` = ngày bắt đầu sớm nhất ≥ hôm nay.

#### `FN-ADM-ASSET-02: Danh mục kho & Cảnh báo` ⚠️
* `GET /api/v1/admin/assets?category=DRESS|SUIT|CAMERA_EQUIPMENT` → `[ { id, code, name, category, size, status, outOfService, nextBookingDate, maintenanceBufferDays } ]`. `outOfService` *(v1.2.9)*: món bị đánh dấu hỏng, khác với *Bảo trì* do giặt hấp.
* `POST /api/v1/admin/assets` (`ROLE_ADMIN`) — `{ code, name, category, size, maintenanceBufferDays }`; `code` theo §1.1 (bỏ khoảng trắng hai đầu, giữ nguyên chữ hoa/thường), trùng (không phân biệt hoa thường) → `409 ASSET_CODE_EXISTS`; `size` trống → `"N/A"`; buffer 0–30.
* *(v1.1)* `PUT /api/v1/admin/assets/{id}` — sửa tên, size, buffer (không đổi `code`); buffer mới chỉ áp dụng cho lượt thuê tạo sau đó.
* `PATCH /api/v1/admin/assets/{id}/status` ✅ *(v1.2.9)* (`ASSET_CREATE`) — `{ "status": "AVAILABLE|MAINTENANCE" }`; giá trị khác → `400`. Các lượt đã giữ không đổi. *(v1.1, chưa làm)* thêm `note` và `RETIRED`; `RETIRED` (thanh lý) ẩn khỏi danh sách đặt và không tính vào tỉ lệ thuê. Không cho `RETIRED` khi còn lượt thuê tương lai.
* `GET /api/v1/admin/assets/conflicts` — liệt kê các cặp lượt thuê của cùng món đồ có khoảng khóa chồng nhau (dữ liệu nhập tay/legacy) để hiển thị cảnh báo đỏ trên trang Kho.

#### `FN-ADM-ASSET-03: Giữ lịch đồ & Lịch sử dụng` ✅ *(v1.2.9, CR-27)*
* **Giữ lịch:** `POST /assets/booking` (FN-ADM-ASSET-01). Gắn với **tối đa một** trong `bookingId`, `contractId`, `leadId` (khách thuê lẻ), gửi nhiều hơn → `400`. Gửi `leadId` của khách đang có hợp đồng `DRAFT`/`DEPOSITED`/`IN_PROGRESS` thì lượt giữ gắn vào hợp đồng mới nhất đó (`contractId` trong kết quả), không gắn khách *(v1.2.15, CR-30)*. Giao diện luôn gửi một. Lịch hẹn đã hủy → `409 INVALID_STATUS_TRANSITION`; hợp đồng đã hủy → `409 CONTRACT_LOCKED`.
* **Duyệt:** người có `ASSET_APPROVE` giữ lịch thì `CONFIRMED` ngay. Người khác thì `PENDING`: món vẫn được giữ, và mọi tài khoản có `ASSET_APPROVE` nhận thông báo riêng "Giữ đồ chờ duyệt ⏳".
  * `POST /api/v1/admin/assets/reservations/{id}/approve` (`ASSET_APPROVE`): `PENDING → CONFIRMED`, báo cho người tạo.
  * `POST /api/v1/admin/assets/reservations/{id}/cancel` (`ASSET_RESERVE` hoặc `ASSET_APPROVE`) — `{ "reason": "..." }` tùy chọn, ≤ 200. `PENDING`/`CONFIRMED → CANCELLED`, món được nhả. Không có `ASSET_APPROVE` thì chỉ hủy được giữ lịch do mình tạo (`403 FORBIDDEN`). Người khác hủy hoặc từ chối thì người tạo nhận thông báo kèm lý do.
* **Tra cứu đồ trống:** `GET /api/v1/admin/assets/availability?category=DRESS&startDate=2026-10-12&endDate=2026-10-14&size=M` → mỗi món: `{ id, code, name, size, available, busyUntil: "2026-10-17"|null, conflictReason }` — cùng thuật toán FN-ADM-ASSET-01, không ghi DB. `size` tùy chọn, không phân biệt hoa thường. `busyUntil = null` khi `available = false`: món đang ngưng dùng.
* **Lịch từng món:** `GET /api/v1/admin/assets/{id}/reservations` → mọi lượt chưa hủy, mới nhất trước. **Của một lịch hẹn hoặc hợp đồng:** `GET /api/v1/admin/assets/reservations?bookingId=` hoặc `?contractId=` (đúng một, nếu không `400`; hợp đồng gồm cả lượt giữ qua các buổi của nó và, khi hợp đồng đang chạy (`DRAFT`/`DEPOSITED`/`IN_PROGRESS`), lượt đã giữ cho khách của hợp đồng *(v1.2.15, CR-30)*), theo ngày nhận, không có lượt đã hủy.
* **Phần tử:** `{ id, assetId, assetCode, assetName, bookingId, contractId, contractNumber, clientName, startDate, endDate, lockEndDate, status, createdById, pickedUpAt, pickedUpByName, returnNote }`. `contractId` lấy từ lịch hẹn nếu giữ qua lịch hẹn.
* Hủy hoặc từ chối lịch hẹn, hủy hợp đồng → các giữ lịch `PENDING`/`CONFIRMED` gắn với nó tự hủy; đồ đã giao thì giữ nguyên để còn nhận trả.
* **UI:**
  1. Giữ lịch từ ba nơi: trang Kho (bấm vào món), thẻ lịch hẹn (nút "Trang phục & thiết bị"), tab Lịch trình của hợp đồng. Chọn loại, size và khoảng ngày (mặc định ngày buổi hoặc ngày cưới −1 → +1); món bận bị mờ, kèm "Bận đến dd/MM" và lý do.
  2. Trang Kho → món → "Lịch sử dụng": ngày thuê màu hồng, ngày giặt hấp màu vàng, tên khách; bấm mã hợp đồng để mở hợp đồng.
  3. Lỗi `409` hiện trong hộp thoại và danh sách đồ trống được tải lại.

#### `FN-ADM-ASSET-04: Giao & Nhận trả đồ` ✅ *(v1.2.9, CR-27)*
* **Quyền:** `ASSET_RESERVE`.
* `POST /api/v1/admin/assets/reservations/{id}/pickup` — `CONFIRMED → PICKED_UP`, ghi người giao và thời điểm. Chưa tới ngày nhận, còn chờ duyệt, hoặc món đang ở khách khác → `409 INVALID_STATUS_TRANSITION`; món đang ngưng dùng → `409 ASSET_NOT_AVAILABLE`.
* Quá ngày trả mà chưa trả: món vẫn *Đang thuê* và vẫn bị khóa, tính như được trả hôm nay (`hôm nay + maintenance_buffer_days`).
* `POST /api/v1/admin/assets/reservations/{id}/return` — `{ "returnDate": "2026-10-15", "condition": "OK|NEEDS_REPAIR", "note": "" }` → `PICKED_UP → RETURNED`. `returnDate` từ ngày nhận đến hôm nay, ngoài khoảng → `400`; `note` ≤ 200.
  * **Tính lại** `end_date = returnDate`, `lock_end_date = returnDate + maintenance_buffer_days`: trả trễ thì khóa lâu hơn, trả sớm thì nhả sớm hơn.
  * `NEEDS_REPAIR` → món `MAINTENANCE` thủ công (ngưng dùng), không giữ lịch được cho tới khi bật lại.
  * Lượt kế tiếp bị ảnh hưởng (trùng thời gian khóa mới, hoặc món hỏng mà còn lượt sau) → vẫn lưu, cả studio nhận thông báo "Ảnh hưởng lịch thuê kế tiếp 🚨".
* `GET /api/v1/admin/assets/handover` → `{ pending, toPickup, toReturn, overdueReturns }` tính theo hôm nay: chờ duyệt; `CONFIRMED` đang trong khoảng thuê; `PICKED_UP` trả hôm nay; `PICKED_UP` quá ngày trả. Hiện ở đầu trang Kho.


#### `FN-ADM-ASSET-05: Nhập kho từ file CSV / Excel` ✅ *(v1.2.13, CR-19)*
* **Quyền:** `ASSET_CREATE` (như thêm từng món).
* **File:** `.csv` (UTF-8, có hoặc không BOM; phân cách `,` hoặc `;`, đoán từ dòng đầu; ô có dấu `"` theo chuẩn CSV) hoặc `.xlsx`. Dòng đầu (của mỗi sheet) là tiêu đề, bỏ qua.
* **Nhiều sheet (`.xlsx`):** sheet **đúng mẫu** khi 3 ô tiêu đề đầu là Mã, Tên, Loại (không phân biệt hoa thường, có dấu hay không). Không gửi `sheets` → đọc mọi sheet đúng mẫu, gộp theo thứ tự trong file; không sheet nào đúng mẫu → đọc sheet đầu. Gửi `sheets` → chỉ đọc các sheet đó (tên không có trong file → `400`). Giới hạn 1.000 dòng tính chung các sheet được đọc (vượt: xem trước trả `200` với `tooManyRows = true`, `sheets` đầy đủ, `rows` rỗng, để bỏ bớt sheet; nhập thật trả `400`); cùng mã ở hai sheet là trùng trong file. Các cột theo thứ tự: **Mã, Tên, Loại, Size, Số ngày giặt hấp**. Dòng trống bỏ qua. File mẫu CSV tải ngay trên trang (không cần endpoint).
* `POST /api/v1/admin/assets/import` — `{ "fileName": "kho.xlsx", "content": "<base64>", "apply": false, "updateExisting": false, "sheets": ["Váy", "Vest"] | null }`:
  * `apply = false`: chỉ xem trước, không ghi DB. `apply = true`: nhập các dòng hợp lệ trong một transaction, bỏ qua dòng lỗi.
  * Đuôi file khác `.csv`/`.xlsx`, `content` không phải base64, file > 2 MB, đọc không được, hoặc nhập thật (`apply = true`) quá 1.000 dòng dữ liệu → `400 BAD_REQUEST` (không nhập gì).
* **Kiểm tra từng dòng** (cùng quy tắc FN-ADM-ASSET-02):
  * Mã theo §1.1: bắt buộc, tối đa 20 ký tự, giữ nguyên như nhập; trùng mã trong file hoặc với món đã có so không phân biệt hoa thường *(v1.2.14, CR-36)*; Tên 1–200; Loại là `Váy`/`Vest`/`Thiết bị` (không phân biệt hoa thường, nhận cả `DRESS`/`SUIT`/`CAMERA_EQUIPMENT`); Size ≤ 20, trống → `N/A`; Số ngày giặt hấp bắt buộc, số nguyên 0–30.
  * Cùng mã xuất hiện lần nữa trong file → dòng sau lỗi "Trùng mã trong file".
  * Mã đã có trong kho của studio: `updateExisting = false` → **bỏ qua**; `true` → **cập nhật** tên, size, số ngày giặt hấp (các lượt thuê đã có giữ nguyên khoảng khóa). Loại khác món đã có → lỗi (không đổi loại qua file).
* **Output (200):** `{ applied, created, updated, skipped, errors, tooManyRows, sheets: [ { name, matches, rows, selected } ], rows: [ { sheet, row, code, name, category, size, maintenanceBufferDays, status, error } ] }`. `sheets`: mọi sheet của file (`.csv` có một, `name = null`), `rows` = số dòng dữ liệu (tối đa 1.001, nghĩa là "hơn 1.000"), `selected` = có được đọc lần này. `row` = số dòng trong sheet (tiêu đề là dòng 1); `status` ∈ `NEW | UPDATE | SKIP | ERROR`; với xem trước, các số đếm là số sẽ xảy ra khi nhập.
* Hai người nhập cùng mã một lúc: người sau nhận `409 ASSET_CODE_EXISTS`, cả lần nhập đó không ghi gì; xem trước lại rồi nhập.
* **UI:** trang Kho → "Nhập từ file" (người có `ASSET_CREATE`): tải file mẫu, chọn file; file nhiều sheet thì hiện danh sách sheet (tên, đúng/khác mẫu, số dòng) có ô tick, mặc định tick theo `selected`, đổi tick thì xem trước lại; ô "Cập nhật món trùng mã", bảng xem trước (Mới / Cập nhật / Bỏ qua / Lỗi kèm lý do), nút "Nhập N dòng"; xong báo đã thêm, cập nhật, bỏ qua bao nhiêu. Bản demo không có backend chỉ đọc CSV.
---

### MODULE 9: DANH MỤC & VẬN HÀNH (PACKAGES, STAFF, NOTIFICATIONS, SEARCH, SETTINGS)

#### `FN-ADM-PKG-01: Gói dịch vụ` ⚠️
* `GET /api/v1/admin/packages` — gói của studio (`vendor_id IS NULL`), sắp xếp giá giảm dần: `[ { id, name, type, price, features: [string], isActive } ]`.
* `POST /api/v1/admin/packages` (`ROLE_ADMIN`) — `{ name (≤200), type (≤100), price (>0), features: [≤20 mục, mỗi mục ≤255] }`.
* `PATCH /api/v1/admin/packages/{id}/active` (`ROLE_ADMIN`) — `{ "isActive": false }`. Gói tắt không xuất hiện khi tạo lịch/hợp đồng mới nhưng hợp đồng cũ không bị ảnh hưởng.
* *(v1.2.2)* `PUT /api/v1/admin/packages/{id}` (`ROLE_ADMIN`) — body và kiểm tra như `POST`, thay toàn bộ `features`, trả item. Hợp đồng đã tạo giữ tên gói, giá và danh sách quyền lợi đã chụp khi tạo. Đổi giá ghi nhật ký khi có §3.2.
* *(v1.2.2)* `DELETE /api/v1/admin/packages/{id}` (`ROLE_ADMIN`) — còn hợp đồng hoặc lịch hẹn tham chiếu gói → `409 PACKAGE_IN_USE` (chỉ tắt được). Gói của studio khác → `404`.

#### `FN-ADM-STAFF-01: Nhân sự` ⚠️
* `GET /api/v1/admin/staff` → `[ { id, code, name, position, phone, workStatus: "WORKING|ON_LEAVE", completedThisMonth, accountEmail } ]`, sắp xếp theo `code`. `accountEmail` = email tài khoản đăng nhập gắn với hồ sơ, `null` nếu chưa có *(v1.2.2)*. `completedThisMonth` = số lịch hẹn (không `CANCELLED`) mà nhân sự được phân công, có `event_date` **từ ngày 1 của tháng đến hết hôm nay** (lịch tương lai trong tháng chưa tính) — làm cơ sở tính hoa hồng.
* `POST /api/v1/admin/staff` (`ROLE_ADMIN`) — `{ name, phone, position }`, sinh `NV-xxx`, `workStatus = WORKING`.
* *(v1.1)* `PUT /api/v1/admin/staff/{id}` và `PATCH /api/v1/admin/staff/{id}/work-status`. Nhân sự `ON_LEAVE` không được chọn khi phân công lịch mới (`400 BAD_REQUEST`). Không xóa cứng nhân sự.

#### `FN-ADM-STAFF-02: Giao việc (Admin)` ✅
* `GET /api/v1/admin/staff/{staffId}/tasks`, `POST /api/v1/admin/staff/{staffId}/tasks` (`{ title ≤255, dueDate, notes ≤1000 }`), `PATCH /api/v1/admin/staff/tasks/{taskId}` (`{ "completed": true }`), `DELETE /api/v1/admin/staff/tasks/{taskId}` — `ROLE_ADMIN`.
* Item: `{ id, staffId, title, dueDate, notes, completed }`. *(v1.2.4)* Giao việc gửi thông báo riêng "Việc mới được giao 📝" cho tài khoản của nhân sự được giao (nếu có).

#### `FN-ADM-STAFF-03: Tự phục vụ cho nhân viên (Staff Self-service)` 🆕
* `GET /api/v1/admin/me/tasks?completed=false` — công việc của chính mình.
* `PATCH /api/v1/admin/me/tasks/{taskId}` — `{ "completed": true }`; task không thuộc mình → `404 NOT_FOUND`.
* Kết hợp FN-ADM-CAL-04 (cập nhật trạng thái lịch của mình), FN-ADM-ASSET-04 (giao/nhận đồ), FN-ADM-DASH-03.
* UI dùng tốt trên điện thoại (≥ 360px): menu nhân viên gồm *Hôm nay*, *Lịch của tôi*, *Việc của tôi*, *Kho*, *Khách hàng*.

#### `FN-ADM-NOTI-01: Thông báo` ⚠️
* `GET /api/v1/admin/notifications?page&size` → `[ { id, title, description, createdAt, read, link } ]`, mới nhất trước. *(v1.1)* phân trang + `link` (đường dẫn trong app, ví dụ `/contracts?id=...`) để bấm mở đúng màn hình.
* `PATCH /api/v1/admin/notifications/{id}/read`, `PATCH /api/v1/admin/notifications/read-all`.
* *(v1.2.4)* Thông báo có người nhận: `recipient_user_id`, kèm `studio_id`. Để trống = thông báo chung của studio. Mỗi người thấy 30 thông báo mới nhất gồm thông báo chung và thông báo gửi riêng cho mình; đánh dấu đọc thông báo riêng của người khác → `404`. Trạng thái đọc của thông báo chung vẫn dùng chung cho cả studio.
* *(v1.2.4)* Gửi riêng: lịch chờ duyệt (người có quyền duyệt), lịch được duyệt hoặc bị từ chối (người tạo và người được phân công), việc được giao (người nhận việc). Không gửi cho chính người vừa thao tác.
* Sự kiện sinh thông báo: hợp đồng mới, thu tiền, tất toán, lịch hẹn mới/hủy, việc được giao, đợt sắp đến hạn/quá hạn, trả đồ trễ, khách chấp nhận hợp đồng online.

#### `FN-ADM-SEARCH-01: Tìm kiếm toàn cục (Ctrl+K)` ⚠️
* `GET /api/v1/admin/search?q=` → tối đa 8 kết quả `[ { id, label, kind } ]`:
  * `kind = "contract"` — tìm theo tên khách, SĐT, số hợp đồng; `label` = `HD-102 (Tên khách) • SĐT`.
  * `kind = "lead"` — tìm theo tên, SĐT; `label` = `Tên • SĐT`.
  * Tối đa 4 kết quả mỗi loại, không phân biệt hoa thường, escape ký tự `%`, `_` người dùng nhập. `q` rỗng → 2 hợp đồng + 2 khách mới nhất.
* *(v1.1)* Thêm `kind`: `"booking"` (tên khách), `"asset"` (mã/tên trang phục), `"staff"` (tên nhân sự); thêm `url` là route frontend để điều hướng: `lead → /customers?id={id}` (mở slide-over), `contract → /contracts?id={id}`, `booking → /bookings?date={date}&id={id}`, `asset → /assets?id={id}`, `staff → /staff?id={id}`. Các trang đích phải đọc query `id` để tự mở chi tiết. Kết quả tôn trọng quyền xem (§1.5).

#### `FN-ADM-SUP-01: Danh bạ nhà cung cấp` ✅ *(v1.2.12, CR-17)*
Sổ riêng của studio ghi những nơi studio hay làm cùng (địa điểm chụp, nhà hàng, đơn vị chụp/quay, makeup, hoa/trang trí) và giá của họ. Không liên quan đến vendor trên app WedPlanner (Module 4B).
* **Quyền:** mọi tài khoản studio xem; thêm, sửa, xóa cần `SUPPLIER_MANAGE`. Dữ liệu riêng từng studio (ADR-0001).
* `GET /api/v1/admin/suppliers` → toàn bộ danh bạ, sắp theo tên. Phần tử:
  `{ id, name, category, contactName, phone, hasZalo, address, links, notes, rating, prices: [ { name, price, unit } ] }`.
  Lọc theo loại và tìm theo tên hoặc khu vực làm trên trang (danh bạ một studio chỉ vài trăm dòng).
* `POST /api/v1/admin/suppliers` (201) và `PUT /api/v1/admin/suppliers/{id}` — cùng thân như phần tử, không có `id`:
  * `name` 1–200; `category` ∈ `VENUE` (Địa điểm chụp), `RESTAURANT` (Nhà hàng/Tiệc), `MEDIA` (Chụp ảnh/Quay phim), `MAKEUP`, `DECOR` (Hoa/Trang trí), `OTHER`.
  * `contactName` ≤ 100; `phone` tùy chọn, theo §1.1; `hasZalo` mặc định `false`; `address` (địa chỉ hoặc khu vực) ≤ 255; `notes` ≤ 1000.
  * `links` ≤ 3 link (Facebook, Google Maps…), mỗi link ≤ 500 ký tự, bắt đầu bằng `http://` hoặc `https://`.
  * `rating` (đánh giá nội bộ) 1–5 hoặc `null`.
  * `prices` ≤ 50 dòng, giữ thứ tự: `name` 1–200, `price` số nguyên VND ≥ 0, `unit` ≤ 50 (ví dụ "/buổi", "/người", "/bàn"; được để trống).
  * Sai → `400` với lỗi từng trường. `{id}` không thuộc studio → `404`.
* `DELETE /api/v1/admin/suppliers/{id}` — xóa luôn bảng giá. Phiếu chi đã gắn vẫn giữ nguyên, chỉ bỏ liên kết (`supplierId = null`).
* **Bảng `suppliers`** (V28): `studio_id`, `name`, `category`, `contact_name`, `phone`, `has_zalo`, `address`, `links TEXT[]`, `notes`, `rating SMALLINT NULL`. **`supplier_prices`**: `supplier_id` (`ON DELETE CASCADE`), `position`, `name`, `price NUMERIC(15,0)`, `unit`. `payment_transactions.supplier_id` (`ON DELETE SET NULL`).
* **UI:** menu "Nhà cung cấp" cho mọi tài khoản: lọc theo loại, ô tìm theo tên/khu vực, thẻ hiện loại, khu vực, đánh giá, người liên hệ và vài dòng giá đầu; bấm để xem đủ hoặc sửa. Form phiếu chi có ô "Nhà cung cấp" khi chọn loại Chi. Form lịch hẹn có ô "Chọn từ danh bạ" (nhà cung cấp loại Địa điểm chụp hoặc Nhà hàng) điền sẵn địa chỉ vào `venueAddress`; lịch hẹn không lưu liên kết.

#### `FN-ADM-SET-01: Cài đặt studio` ⚠️
* *(v1.2.0)* Mỗi studio một dòng `studio_settings` (khóa `studio_id`); endpoint đọc/sửa dòng của studio người gọi.
* `GET /api/v1/admin/settings/studio` (mọi vai trò), `PUT /api/v1/admin/settings/studio` (`ROLE_ADMIN`).
* *(v1.2.1)* `logo` (quy tắc như FN-PLT-01): form luôn gửi logo hiện tại, `null` = xoá. Logo hiện ở menu trái (cả nhân viên), PDF hợp đồng (Endpoint 2) và trang FN-PUB-CONTR-01.
* Trường hiện có: `name ≤200`, `address ≤255`, `taxCode ≤20`, `legalRepresentative ≤100`, `bankInfo ≤500` (bắt buộc cả 5).
* *(v1.1)* Bổ sung: `bankAccount: { bankBin, accountNumber, accountName }` (có cấu trúc để sinh VietQR), `paymentSchedule: [30, 50, 20]`, `deliveryDays: 30`, `bookingSlotMinutes: null`, `zaloPaymentReminder: false`, `requireFullPaymentBeforeDelivery: false`, `contractTermsTemplate` (đoạn điều khoản chung in cuối hợp đồng, ≤ 10.000 ký tự).
* *(v1.1.3)* `zaloPhone` (tùy chọn, SĐT §1.1): số Zalo để cặp đôi trên app liên hệ Studio (FN-SVC-02).
* ~~Bảng `studio_settings` chỉ có 1 dòng (`id = 1`)~~ *(thay bởi một dòng mỗi studio, v1.2.0)*. Lưu hồ sơ studio khóa dòng của studio (cùng khóa với việc làm mới token Zalo OA, để không ghi đè refresh token vừa được thay).

#### `FN-ADM-SET-02: Kết nối Zalo OA của studio` ✅
* **Quyền:** `ROLE_ADMIN`. Màn hình: *Cài đặt → Zalo OA*. Hướng dẫn đăng ký OA, mẫu ZNS và lấy refresh token: `docs/setup/zalo-oa-zns.md`.
* `GET /api/v1/admin/settings/zalo-oa` → `{ appId, templateId, hasAppSecret, hasRefreshToken, configured, accessTokenExpiresAt }`. **Không bao giờ** trả App Secret, refresh token hay access token.
* `PUT /api/v1/admin/settings/zalo-oa` — `{ "appId" (bắt buộc, ≤50), "appSecret" (≤255), "refreshToken" (≤2000), "templateId" (bắt buộc, ≤50) }`; `appSecret`/`refreshToken` rỗng hoặc null = giữ giá trị đang lưu. Đổi App ID, secret hoặc refresh token → xoá access token đang lưu. `configured = true` khi đủ App ID, secret, refresh token và template.
* Lưu ở các cột `studio_settings.zalo_oa_*`, `zns_contract_template_id` (migration V17); khi chuyển sang nhiều studio, cấu hình này đi theo từng studio.

---

## 2. QUY TRÌNH PHÁT TRIỂN & CHUYỂN GIAO (AGENT EXECUTION INSTRUCTIONS)

Khi Agent thực hiện viết mã nguồn theo tài liệu này:
* **Phiên bản Framework Backend chuẩn:** **Spring Boot 4.x** (chạy trên nền Java 21+, sử dụng chuẩn package `jakarta.*` cho Persistence và Validation). Schema DB do **Flyway** quản lý: mọi thay đổi bảng/cột là một migration mới `backend-common/src/main/resources/db/migration/V{n}__mo_ta_snake_case.sql` (`n` = phiên bản lớn nhất + 1), sửa entity trong cùng PR; **không** sửa/đổi tên/xóa migration đã phát hành (CI và agent đều chặn); thay đổi phải tương thích ngược (thêm cột nullable → backfill → `NOT NULL` ở migration sau); không đưa dữ liệu demo vào migration. Hibernate chạy `ddl-auto=validate`. Chi tiết: `backend-common/src/main/resources/db/README.md`.
* **Ưu tiên triển khai Phần B (v1.1):** (1) Nhóm A: FN-ADM-AUTH-01..04, §1.6 trạng thái hợp đồng, FN-ADM-ASSET-01 điều kiện hai chiều (đã đúng trong code), bổ sung phân trang. (2) FN-ADM-ASSET-03/04, FN-ADM-CRM-03, FN-ADM-FIN-02. (3) FN-ADM-CAL-03, FN-ADM-CONTR-02 sửa/hủy, FN-ADM-USER-01. (4) FN-PUB-CONTR-01, FN-ADM-STAFF-03, FN-ADM-SEARCH-01 điều hướng.
1. **Bước 1 (Backend Common - Spring Boot 4):**
   * Định nghĩa các JPA Entities tương ứng với các bảng ở §6 của tài liệu tổng quan.
   * Tạo các Enum chính xác: `Role`, `PlanStatus`, `GuestStatus`, `BookingStatus`, `ContractStatus`, `PaymentStatus`, `InstallmentStatus`, `LeadStage`, `AssetCategory`, `AssetStatus`, `ReservationStatus`, `TransactionType`, `StaffWorkStatus`. Giá trị theo §1.6.
   * Logic chuyển trạng thái đặt trong entity/domain service (ví dụ `Contract.applyPayment`), không rải trong controller.
2. **Bước 2 (API Contracts - Spring Boot 4 REST):**
   * Thiết kế đầy đủ Data Transfer Objects (Request DTO, Response DTO) có chứa Jakarta Bean Validation annotations (`@NotBlank`, `@NotNull`, `@Min`, `@Pattern`).
   * Quyền: thêm luật URL trong `SecurityConfig` **và** `@PreAuthorize` theo §1.5. Mỗi endpoint mới cần integration test cho: thành công, validation 400, `ROLE_STAFF` bị 403 (nếu chỉ Admin), và các mã lỗi nghiệp vụ.
3. **Bước 3 (Admin Frontend React + TS):**
   * Triển khai các Component bám sát từng State và Props được nêu ở Phần B (Quick Actions, Calendar Grid, A4 Contract Modal, Kanban Board, Reservation Picker, Installment Table).
   * Mỗi API có nhánh mock tương ứng trong `src/api/mock` để chạy demo không cần backend.
4. **Bước 4 (Client Mobile Flutter + Dart):**
   * Triển khai các Screen bám sát từng State và Widget ở Phần A (Role Picker, AI Chat Screen, Plan Management Tabs, Guest List Filter).

---

## 3. YÊU CẦU PHI CHỨC NĂNG (NON-FUNCTIONAL REQUIREMENTS) *(v1.1)*

### 3.1. Hiệu năng & Khả dụng
| Hạng mục | Mục tiêu |
| :--- | :--- |
| API danh sách/chi tiết (≤ 10.000 hợp đồng, 50.000 giao dịch) | p95 < 300 ms |
| `dashboard/stats`, `revenue-chart` | p95 < 500 ms (có thể cache Redis 60 giây, xóa cache khi ghi giao dịch) |
| Xuất PDF hợp đồng | < 3 giây (lần đầu), < 300 ms khi đã lưu MinIO |
| Tải trang Web Admin lần đầu (4G) | LCP < 2,5 giây; bundle JS chính < 300 KB gzip (lazy-load theo route) |
| Khả dụng | 99,5%/tháng giờ hành chính (08:00–22:00); bảo trì báo trước 24 giờ |

### 3.2. Nhật ký thao tác (Audit Log)
* Bảng `audit_logs`: `id`, `actor_user_id`, `action` (ví dụ `CONTRACT_CREATE`, `TRANSACTION_VOID`, `USER_ROLE_CHANGE`), `entity_type`, `entity_id`, `before` (JSONB), `after` (JSONB), `ip`, `created_at`.
* Bắt buộc ghi cho: hợp đồng (tạo/sửa/hủy/bàn giao/chia sẻ/thu hồi link), giao dịch (tạo/hủy), tài khoản (tạo/đổi quyền/khóa/reset mật khẩu), cài đặt studio, giá gói dịch vụ, đăng nhập thất bại/thành công.
* Chỉ Admin xem: `GET /api/v1/admin/audit-logs?page&size&entityType&entityId&actorId&from&to`. Lưu tối thiểu 2 năm; không ai sửa/xóa được qua API.

### 3.3. Sao lưu & Phục hồi
* PostgreSQL: `pg_dump` hằng ngày lúc 02:00, giữ 30 bản; bản tuần sao chép ra lưu trữ ngoài máy chủ (offsite), giữ 12 tuần. MinIO: sao chép bucket `contracts` hằng ngày.
* **RPO ≤ 24 giờ, RTO ≤ 4 giờ.** Diễn tập khôi phục ít nhất mỗi quý và ghi biên bản.

### 3.4. Dữ liệu cá nhân & Bảo mật
* Tuân thủ quy định về bảo vệ dữ liệu cá nhân của Việt Nam (Nghị định 13/2023/NĐ-CP và Luật Bảo vệ dữ liệu cá nhân 2025 — **cần pháp chế xác nhận** phạm vi áp dụng): chỉ thu thập dữ liệu cần cho dịch vụ (tên, SĐT, địa chỉ tổ chức), ghi nhận nguồn/đồng ý khi tạo khách hàng tiềm năng.
* Khách hàng `LOST` hoặc `NEW_LEAD` không phát sinh hợp đồng sau 24 tháng → ẩn danh hóa (tên → "Khách #id", xóa SĐT). Hợp đồng và chứng từ kế toán giữ theo thời hạn lưu trữ kế toán (≥ 10 năm), không ẩn danh.
* Hỗ trợ yêu cầu của chủ thể dữ liệu (xem/sửa/xóa) qua thao tác Admin + nhật ký.
* Không ghi SĐT, email, token, mật khẩu vào log ứng dụng (che dạng `090***222`). Mật khẩu BCrypt (cost ≥ 10). HTTPS bắt buộc ngoài môi trường dev; `JWT_SECRET` ≥ 32 byte, chỉ qua biến môi trường.
* Header bảo mật tại gateway: `Strict-Transport-Security`, `X-Content-Type-Options: nosniff`, `Content-Security-Policy` cho SPA, `Referrer-Policy: no-referrer` cho trang `/c/{token}`.

### 3.5. Trải nghiệm, Trợ năng & Trình duyệt
* Ngôn ngữ giao diện tiếng Việt; số tiền định dạng `245.000.000đ`, ngày `dd/MM/yyyy`.
* Trợ năng mức cơ bản WCAG 2.1 AA: điều hướng bàn phím đầy đủ (Kanban có thao tác thay thế cho kéo thả — menu "Chuyển giai đoạn"), focus nhìn thấy được, độ tương phản chữ ≥ 4.5:1, mọi icon-button có `aria-label`, modal bẫy focus và đóng bằng `Esc`.
* Trình duyệt hỗ trợ: 2 phiên bản mới nhất của Chrome, Edge, Safari (macOS & iOS), Firefox. Bề rộng tối thiểu 360px (nhân viên dùng điện thoại); bảng dữ liệu cuộn ngang trên màn hình hẹp.
* Mọi thao tác ghi hiển thị trạng thái đang xử lý và chống bấm 2 lần; lỗi API hiển thị `message` từ backend.
