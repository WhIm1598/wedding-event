# Đề xuất thay đổi từ góp ý của studio (22/12/2026)

> **Trạng thái:** chủ dự án duyệt làm 29/12/2026 (trừ CR-34, chờ PO) · **Ngày:** 2026-12-29
> **Nguồn:** `docs/templates/Change_Request_22_12.docx`. File gồm các góp ý 13/12, 15/12, 18/12 (đã làm ở CR-01 … CR-28) và **8 góp ý mới ngày 22/12**, viết thành CR-29 … CR-36 dưới đây.
> **Phạm vi:** admin-console (web quản lý studio). Không đổi app WedPlanner.
> **Liên quan:** [`2026-12-14-studio-feedback.md`](2026-12-14-studio-feedback.md) (CR-14 … CR-28), [`2026-12-wedding-master-plan.md`](2026-12-wedding-master-plan.md) (CR-01 … CR-13).

**Độ lớn:** S ≈ 1–2 ngày · M ≈ 3–5 ngày. Đã tính backend, test, web và dữ liệu demo (mock).

| CR | Góp ý 22/12 | Độ lớn | Tình trạng |
|---|---|---|---|
| CR-29 | Giảm giá % trên từng gói của hợp đồng | M | ✅ Đã làm (spec v1.2.19, migration V30) |
| CR-30 | Giữ đồ từ Kho gắn hợp đồng nhưng không hiện trong hợp đồng | S | ✅ Đã sửa (spec v1.2.15) |
| CR-31 | Nhân viên tạo hợp đồng nhưng Lịch sử không ghi | S | Không tái hiện được trên code hiện tại; đã thêm test, cần kiểm tra bản đang chạy trên VM |
| CR-32 | Tóm tắt hợp đồng chưa có người phụ trách | S | ✅ Đã làm (spec v1.2.16) |
| CR-33 | Buổi trong lịch trình hợp đồng cần mô tả công việc | S | ✅ Đã làm (spec v1.2.18, migration V29) |
| CR-34 | Việc giao trong hồ sơ nhân sự không hiện ở trang của nhân viên | S | **Chờ PO** |
| CR-35 | Pipeline: không kéo khách của người khác, khách đã cọc không kéo lùi | S | ✅ Đã làm (spec v1.2.17) |
| CR-36 | Nhập kho không bắt buộc dạng mã sản phẩm | S | ✅ Đã làm (spec v1.2.14) |

---

### CR-29. Giảm giá % trên từng gói của hợp đồng

- **Góp ý gốc (22/12 #1):** thêm discount khi tạo hợp đồng, ô % giảm nằm cùng dòng với giá từng gói. Ví dụ: thuê áo thứ 2 giảm 10% thì Váy 1 giữ giá, Váy 2 giảm 10%; đặt Combo A được giảm 15% cho Combo B thì Combo A giữ giá, Combo B giảm 15%.
- **Hiện tại:** mỗi dòng gói chỉ có giá. Studio ghi tay "Giảm 10% cho gói Combo V1" vào Ghi chú, tổng hợp đồng vẫn tính giá đầy đủ.
- **Sau thay đổi:**
  - Mỗi dòng gói có thêm ô **"% giảm"** (số nguyên 0–100, để trống = 0), nằm cùng dòng với giá.
  - Tiền của dòng = giá × (100 − %) / 100, làm tròn đến đồng. **Tổng hợp đồng = tổng tiền các dòng sau giảm.** Cọc, còn nợ và các đợt thanh toán tính trên tổng này.
  - Tóm tắt hợp đồng, bản in và trang khách xem hiện giá gốc, "−10%" và tiền sau giảm của dòng có giảm.
  - Lịch sử ghi khi % giảm của một dòng đổi.
  - Dữ liệu: `contract_items.discount_percent` (migration mới, mặc định 0). API: `items[].discountPercent` trong yêu cầu tạo và sửa, `items[].discountPercent` + `items[].amount` trong kết quả.
- **Không làm:** giảm theo số tiền cố định, giảm trên cả hợp đồng.

### CR-30. Lỗi: giữ đồ từ Kho không hiện trong hợp đồng

- **Góp ý gốc (22/12 #2):** vào Kho → chọn sản phẩm → Giữ lịch, gắn với hợp đồng, nhưng mở hợp đồng thì không thấy. Làm ngược lại (giữ đồ từ trong hợp đồng) thì Kho có hiện.
- **Hiện tại (đã tìm trong code):** hộp "Giữ lịch" ở Kho cho chọn **hợp đồng** hoặc **khách**. Chọn tên khách (CR-27) thì món đồ chỉ gắn với khách. Phần giữ đồ của hợp đồng chỉ đọc món gắn với chính hợp đồng hoặc với buổi của hợp đồng, nên món gắn với khách không hiện.
- **Sau thay đổi:**
  - Phần giữ đồ của hợp đồng hiện **cả món đã giữ cho khách của hợp đồng đó**. Cách này sửa luôn dữ liệu đã có.
  - Khi giữ đồ cho một khách đã có hợp đồng còn hiệu lực, món đồ gắn thẳng vào hợp đồng đó (chọn hợp đồng mới nhất nếu có nhiều).
  - Trong hộp chọn, các khách đã có hợp đồng ghi kèm mã hợp đồng.

### CR-31. Lỗi: nhân viên tạo hợp đồng nhưng Lịch sử không ghi

- **Góp ý gốc (22/12 #3):** nhân viên Bùi A tạo hợp đồng nhưng không được ghi ở Lịch sử.
- **Hiện tại:** code ghi "Tạo hợp đồng: …, tổng …" kèm tên người tạo ngay khi lưu (CR-21). Chưa tái hiện được lỗi.
- **Việc làm:** tái hiện bằng tài khoản nhân viên trên backend thật, thêm test cho trường hợp nhân viên tạo hợp đồng, sửa nếu tìm ra nguyên nhân. Nếu không tái hiện được: báo chủ dự án kiểm tra phiên bản đang chạy trên VM.
- **Kết quả (29/12):** test `PermissionApiTest.aContractCreatedByStaffIsInItsHistoryUnderTheirName` — nhân viên chỉ có quyền tạo hợp đồng, tạo hợp đồng cọc 0 và có cọc: Lịch sử đều có "Tạo hợp đồng: …" kèm tên nhân viên, cả nhân viên và quản lý đều xem thấy. Code không có lỗi; nhiều khả năng VM đang chạy backend cũ hơn CR-21 (lịch sử hợp đồng). Cần build lại `admin-backend` trên VM rồi thử lại với tài khoản Bùi A.

### CR-32. Người phụ trách trong tóm tắt hợp đồng

- **Góp ý gốc (22/12 #4):** tóm tắt hợp đồng khi bấm vào chưa có người phụ trách.
- **Hiện tại:** khách hàng có người phụ trách (CR-25), hợp đồng thì không hiện.
- **Sau thay đổi:**
  - Tab Thông tin của hợp đồng có dòng **"Người phụ trách"**: người phụ trách khách của hợp đồng đó. Khách chưa có người phụ trách thì ghi "Chưa giao".
  - Không thêm trường mới vào hợp đồng; đổi người phụ trách vẫn làm ở hồ sơ khách. API: `contract.assigneeName` (chỉ đọc).

### CR-33. Mô tả công việc cho buổi trong lịch trình hợp đồng

- **Góp ý gốc (22/12 #5):** trong tóm tắt hợp đồng → tab Lịch trình → Thêm buổi, cần thêm phần mô tả công việc. Sau khi giao việc, buổi đó phải hiện ở lịch của tài khoản nhân viên được giao.
- **Hiện tại:** buổi có loại, ngày giờ, địa điểm, nhân sự; không có mô tả. Nhân viên được giao **đã thấy** buổi trên Lịch Trình của mình (CR-26), với điều kiện tài khoản gắn hồ sơ nhân sự (CR-24).
- **Sau thay đổi:**
  - Ô **"Mô tả công việc"** (tối đa 1000 ký tự, không bắt buộc) khi thêm buổi, ở cả tab Lịch trình của hợp đồng và trang Lịch Trình.
  - Mô tả hiện trong chi tiết buổi trên Lịch Trình, trong tab Lịch trình của hợp đồng, và trong thông báo gửi người được giao.
  - Dữ liệu: `bookings.description` (migration mới). API: `description` trong yêu cầu tạo và trong kết quả.

### CR-34. Việc được giao hiện ở trang của nhân viên — *chờ PO*

- **Góp ý gốc (22/12 #6):** giao việc trong hồ sơ nhân sự không hiện ở trang của nhân viên.
- **Hiện tại:** danh sách việc chỉ người có quyền "Giao việc" mới xem được; nhân viên được giao không thấy.
- **Câu hỏi cho PO:** nhân viên xem việc của mình ở đâu (nhân viên không có trang Tổng quan)? Chủ dự án sẽ bàn với PO; chưa làm.

### CR-35. Pipeline: giữ khách của người phụ trách và không kéo lùi khách đã cọc

- **Góp ý gốc (22/12 #7):** không được kéo khách của người khác. Hợp đồng đã cọc thì không được kéo ngược lại các giai đoạn trước đó.
- **Hiện tại:** ai có quyền "Chăm sóc khách" đều kéo được mọi thẻ sang mọi giai đoạn; chỉ chặn kéo sang "Đang thực hiện"/"Hoàn thành" khi chưa có hợp đồng.
- **Sau thay đổi:**
  - **Khách của người khác:** chỉ người phụ trách khách, Quản lý và người có quyền "Giao khách" mới đổi được giai đoạn. Người khác kéo thì bị từ chối (`403`, "Khách này do … phụ trách"). Khách chưa có người phụ trách thì ai có quyền "Chăm sóc khách" cũng kéo được. Trên Kanban, thẻ người khác phụ trách không kéo được.
  - **Khách đã cọc:** khách có hợp đồng đã cọc (đã cọc, đang thực hiện, hoàn thành) thì không kéo về "Khách mới", "Đang tư vấn", "Chờ cọc" (`409 INVALID_STATUS_TRANSITION`), kể cả Quản lý. Muốn lùi thì hủy hợp đồng (giai đoạn tự đổi như hiện nay).
- **Không đổi:** xem pipeline vẫn thấy toàn bộ (CR-25).

### CR-36. Nhập kho không bắt buộc dạng mã sản phẩm

- **Góp ý gốc (22/12 #8):** nhập file vào Kho không nên bắt buộc dạng mã sản phẩm, vì mỗi công ty có quy cách đặt tên riêng.
- **Hiện tại:** mã phải có dạng `VAY-001` (2–5 chữ, gạch ngang, từ 3 số), cả khi nhập file lẫn khi thêm tay. Mã được đổi sang chữ hoa.
- **Sau thay đổi:**
  - Mã là chữ tự do: không trống, tối đa 20 ký tự (giới hạn của cột), giữ nguyên như studio nhập (không tự đổi chữ hoa).
  - Vẫn không cho trùng mã; so trùng không phân biệt hoa thường (`vay-1` và `VAY-1` là một mã), khi nhập file lẫn khi thêm tay.
  - File mẫu và dòng hướng dẫn trong hộp nhập bỏ câu "mã có dạng VAY-001".
