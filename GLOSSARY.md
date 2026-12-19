# Wedding Event

Ngôn ngữ chung của hai sản phẩm dùng chung một cơ sở dữ liệu: **Lumière Studios admin** (nhân viên studio ảnh cưới) và **WedPlanner** (cặp đôi và nhà cung cấp dịch vụ cưới). Thuật ngữ chuẩn bằng tiếng Anh; định nghĩa bằng tiếng Việt, kèm cách gọi trên giao diện. Khi tên trong code khác thuật ngữ chuẩn, tên trong code được ghi riêng.

## Nền tảng

**Studio** ("Studio"):
Một khách hàng mua thuê bao web admin. Mọi dữ liệu vận hành (khách hàng, hợp đồng, lịch, kho, nhân sự, sổ quỹ, gói dịch vụ, cài đặt) thuộc đúng một Studio và không Studio nào thấy dữ liệu của Studio khác (ADR-0001). Studio *tạm ngưng* hoặc *hết hạn thuê bao* thì người của Studio không đăng nhập được và gói của Studio ẩn khỏi WedPlanner.
_Tên trong code_: `Studio` (bảng `studios`), hồ sơ ở `StudioSettings`; cột `studio_id`
_Avoid_: tenant (trong giao diện và tài liệu nghiệp vụ)

**Platform Admin** ("Quản trị nền tảng"):
Chủ sản phẩm: tạo Studio cùng quản lý đầu tiên, gia hạn hoặc tạm ngưng Studio. Không thuộc Studio nào và không xem được dữ liệu của Studio.
_Tên trong code_: `ROLE_PLATFORM_ADMIN`

## Bán hàng của studio

**Customer** ("Khách hàng"):
Người (thường là một cặp đôi) liên hệ studio, được theo dõi từ lần hỏi đầu tiên đến khi hoàn tất dịch vụ. Vị trí trong pipeline bán hàng là trạng thái của Customer, không phải một khái niệm riêng.
_Tên trong code_: `Lead`
_Avoid_: Lead, khách tiềm năng (khi nói về bản ghi)

**Customer Stage** ("Giai đoạn khách hàng"):
Vị trí của Customer trong pipeline bán hàng: Mới hỏi → Đang tư vấn → Chờ cọc → Đang thực hiện → Đã hoàn thành. Customer ở "Đang thực hiện" khi có ít nhất một Contract đang có hiệu lực, và ở "Đã hoàn thành" khi mọi Contract của họ đều đã là Completed Contract. Customer không chốt, hoặc mọi Contract đều bị hủy, thì "Đã mất" và không hiện trong pipeline.
_Tên trong code_: `LeadStage`

**Assignee** ("Người phụ trách"):
Nhân sự đang chăm một Customer. Người tạo Customer phụ trách trước; người có quyền giao khách đổi sang người khác, ví dụ Sale giao cho Leader khi khách đã chốt, và người nhận được báo.
_Tên trong code_: `Lead.assignee` (một `StaffMember`)

**Customer Activity** ("Ghi chú liên hệ", "Dòng thời gian"):
Một dòng trong lịch sử của Customer: lần gọi, nhắn Zalo, gặp, ghi chú, hoặc dòng hệ thống tự ghi khi tạo khách, chuyển giai đoạn, đổi người phụ trách.
_Tên trong code_: `LeadActivity`

**Contract** ("Hợp đồng"):
Thoả thuận dịch vụ giữa studio và một Customer cho một hay nhiều Service Package, có tổng giá trị và lịch thanh toán. Có hiệu lực từ khi nhận Deposit. Một Contract gồm nhiều Booking.

**Draft Contract** ("Hợp đồng nháp"):
Contract đã soạn nhưng chưa có hiệu lực vì chưa nhận Deposit.

**Completed Contract** ("Hợp đồng đã hoàn thành"):
Contract đã được thanh toán đủ (Paid in Full) và đã bàn giao xong mọi dịch vụ.
_Avoid_: gọi một Contract là hoàn thành chỉ vì đã trả đủ tiền

**Cancelled Contract** ("Hợp đồng đã hủy"):
Contract bị dừng trước khi hoàn thành. Customer không còn nợ; phần đã thu mà không hoàn lại thì studio giữ.

**Paid in Full** ("Đã thanh toán đủ"):
Trạng thái thanh toán của một Contract khi Paid Amount bằng tổng giá trị. Đây không phải trạng thái hoàn thành của Contract.

**Cash Entry** ("Phiếu thu/chi"):
Một dòng thu hoặc chi trong sổ quỹ của studio. Khoản chi (ví dụ giặt ủi trang phục, tiền công cộng tác viên) không gắn với Contract nào, trừ Refund.
_Tên trong code_: `PaymentTransaction`
_Avoid_: Transaction

**Payment** ("Khoản thanh toán"):
Một Cash Entry loại thu gắn với một Contract.

**Refund** ("Hoàn tiền"):
Một Cash Entry loại chi gắn với một Contract, trả lại cho Customer một phần Paid Amount khi đổi gói hoặc hủy.

**Deposit** ("Tiền cọc"):
Đợt thanh toán đầu tiên của một Contract.
_Avoid_: dùng "deposit" cho tổng số tiền đã thu

**Paid Amount** ("Đã thu"):
Tổng mọi khoản đã thu của một Contract, tính cả Deposit, trừ đi các Refund.
_Tên trong spec_: `deposit_amount` (đặt tên sai)

**Service Package** ("Gói dịch vụ"):
Một dịch vụ có giá được bán trọn, do studio hoặc một vendor cung cấp. Gói của studio và gói của vendor là cùng một khái niệm, chỉ khác bên cung cấp.
_Tên trong code mobile_: `ServiceItem`, `VendorService`
_Avoid_: Service item, vendor service

**Vendor** ("Nhà cung cấp"):
Doanh nghiệp dịch vụ cưới không phải studio (ví dụ trang trí, nhà hàng, váy cưới) bán Service Package trên WedPlanner.
_Tên trong code_: `VendorProfile`
_Avoid_: gọi Vendor là "nhà cung cấp" khi đang nói về danh bạ của studio (xem Supplier)

**Supplier** ("Nhà cung cấp" trong web admin, "Danh bạ nhà cung cấp"):
Một nơi studio hay làm cùng (địa điểm chụp, nhà hàng, đối tác chụp/quay, makeup, hoa/trang trí), ghi trong sổ riêng của studio kèm bảng giá. Phiếu chi có thể ghi là trả cho Supplier nào. Không liên quan đến Vendor trên WedPlanner: Supplier không đăng nhập và không bán gì cho cặp đôi.
_Tên trong code_: `Supplier`

**Provider** ("Bên cung cấp"):
Bên đứng sau một Service Package: hoặc là studio, hoặc là một Vendor.

## Vận hành studio

**Booking** ("Lịch hẹn"):
Một buổi hẹn của studio với một Customer, có ngày giờ cụ thể và Staff Member được phân công, ví dụ buổi chụp Pre-wedding, buổi thử váy hay lễ cưới. Booking thuộc một dịch vụ đã bán thì thuộc một Contract; Booking tư vấn trước khi ký thì không.
_Avoid_: dùng "booking" cho việc khách đặt dịch vụ của vendor

**Pending Booking** ("Chờ xác nhận"):
Booking đã lên lịch nhưng khách và nhân sự chưa chốt giờ. Các trạng thái tiếp theo là Đã xác nhận, Đang thực hiện, rồi Hoàn thành hoặc Đã huỷ.
_Tên trong code_: `UPCOMING`
_Avoid_: "Sắp tới" (đó là cách lọc theo ngày, không phải trạng thái)

**Staff Member** ("Nhân sự"):
Người làm việc cho studio và được phân công vào Booking, ví dụ thợ chụp, thợ quay hay chuyên viên trang điểm. Có thể không có tài khoản đăng nhập, ví dụ cộng tác viên.
_Avoid_: Staff account, user (khi nói về người làm việc)

**Asset** ("Đồ trong kho"):
Một món đồ của studio để cho thuê hoặc sử dụng: váy cưới, vest hoặc thiết bị chụp.

**Out of Service** ("Ngưng sử dụng"):
Trạng thái nhân viên đặt tay cho một Asset bị hỏng hoặc đang sửa chữa, nên không cho thuê được. Khác với Maintenance Buffer, vốn tự động sau mỗi Rental.
_Tên trong code_: `AssetStatus.MAINTENANCE` ("Bảo trì")

**Rental** ("Thuê đồ"):
Việc giữ một món đồ trong kho (váy, vest, thiết bị) cho một Booking, một Contract hoặc một Customer thuê lẻ, từ ngày nhận đến ngày trả. Hai Rental của cùng một món đồ không được chồng nhau, kể cả trong Maintenance Buffer. Nhân viên chưa có quyền duyệt giữ lịch thì Rental "Chờ duyệt" nhưng vẫn giữ món đồ. Sau đó món được giao cho khách ("Đã giao") và khách trả lại ("Đã trả"); Maintenance Buffer tính từ ngày trả thật.
_Tên trong code_: `AssetReservation`
_Avoid_: Reservation

**Maintenance Buffer** ("Thời gian bảo trì"):
Số ngày một món đồ bị khoá sau khi khách trả để giặt và bảo trì, trước khi cho thuê tiếp.

## WedPlanner

**Couple** ("Cặp đôi"):
Người dùng app WedPlanner lập Wedding Plan cho đám cưới của mình. Đây là khái niệm khác với Customer của studio, dù ngoài đời có thể là cùng một người.
_Avoid_: Customer (khi nói về người dùng app)

**Wedding Plan** ("Kế hoạch cưới"):
Kế hoạch chung của một Couple cho đám cưới của họ: ngày cưới, ngân sách, checklist công việc và danh sách khách mời.

**Unset Plan** ("Kế hoạch chưa thiết lập"):
Wedding Plan được tạo sẵn khi người dùng chọn vai trò Couple, chưa có ngày cưới và ngân sách.
_Tên trong code_: `PlanStatus.DRAFT`
_Avoid_: Draft (để không lẫn với Draft Contract)

**Plan Task** ("Công việc"):
Một việc trong checklist của Wedding Plan. Tiến độ của kế hoạch là phần trăm Plan Task đã xong.

**Milestone** ("Mốc"):
Nhóm Plan Task theo khoảng thời gian tính ngược từ ngày cưới, ví dụ "Trước 6 tháng".
_Tên trong code_: `monthGroup`

**Budget Item** ("Hạng mục ngân sách"):
Một hạng mục chi tiêu của Wedding Plan, có số dự kiến và số thực chi. Trạng thái "Đã cọc" / "Đã trả đủ" do Couple tự theo dõi với bất kỳ bên cung cấp nào, không liên quan đến Deposit hay Paid in Full của Contract studio.

**Guest** ("Khách mời"):
Một người được mời dự đám cưới trong Wedding Plan, có nhóm và số bàn.

**RSVP** ("Phản hồi tham dự"):
Câu trả lời của Guest: Tham dự, Không tham dự, hoặc Chưa phản hồi.
_Tên trong code_: `GuestStatus` (`PENDING` = Chưa phản hồi)

**Partner** ("Người ghép đôi"):
Người thứ hai tham gia một Wedding Plan bằng Pairing Code. Sau khi ghép, Partner có quyền như người tạo kế hoạch.
_Avoid_: Owner (người tạo kế hoạch không phải một vai trò nghiệp vụ)

**Pairing Code** ("Mã ghép đôi"):
Mã 6 ký tự, dùng một lần trong 24 giờ, để mời Partner vào một Wedding Plan.
_Tên trong code_: `PlanSyncCode`
_Avoid_: Sync code

**Quote Request** ("Yêu cầu báo giá"):
Lời hỏi giá của một Couple cho một Service Package của vendor.

**Vendor Project** ("Dự án"):
Một Quote Request đã được chốt, tức là việc vendor sẽ thực hiện cho một Couple vào một ngày, tại một địa điểm.
_Avoid_: Booking (số lượt đặt của vendor là số Vendor Project)

## Thông báo

**Studio Feed** ("Thông báo thông minh"):
Luồng Notification chung của cả đội studio, không có người nhận riêng.

**Inbox** ("Hộp thư thông báo"):
Luồng Notification của riêng một người dùng WedPlanner, gồm thông báo AI, tin nhắn, ghép đôi và nhắc việc.
