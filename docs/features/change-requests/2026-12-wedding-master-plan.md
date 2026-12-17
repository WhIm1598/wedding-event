# Đề xuất thay đổi từ "Wedding Master Plan" (Excel)

> **Trạng thái:** chờ duyệt · **Ngày:** 2026-12-12
> **Nguồn:** [`docs/templates/wedding-master-plan.md`](../../templates/wedding-master-plan.md), bản chuyển của file Excel mẫu kế hoạch cưới dành cho cặp đôi.
> **Phạm vi:** file Excel là việc của **cặp đôi** nên thuộc về app WedPlanner. Admin-console vẫn là công cụ quản lý studio (CRM).
> Tài liệu này chỉ lấy từ file những việc mà **studio phải làm cho khách**, để đề xuất tính năng cho admin-console.
> Phụ lục cuối ghi những gì nên dành cho app mobile.

**Cách duyệt:** mỗi CR có một ô `Quyết định`. Đánh `[x]` vào một lựa chọn và ghi chú nếu cần. CR được duyệt sẽ được viết thành đặc tả `FN-…` trong `detailed_functional_specification.md` trước khi làm.
**Độ lớn:** S ≈ 1–2 ngày · M ≈ 3–5 ngày · L ≈ 1–2 tuần (gồm backend, test, web, mock).

---

## 1. Tóm tắt

| CR | Tên | Lấy ý từ Excel | Độ lớn | Phụ thuộc | Liên quan góp ý demo |
|---|---|---|---|---|---|
| [CR-01](#cr-01-ngày-cưới-trên-hợp-đồng--đếm-ngược) | Ngày cưới trên hợp đồng + đếm ngược | Thiết lập, 0. Tổng quan | S | — | #4 lịch trình |
| [CR-02](#cr-02-mẫu-quy-trình-công-việc-theo-gói) | Mẫu quy trình công việc theo gói | 1.1, 1.2 | L | CR-01 | **#3 giao việc** |
| [CR-03](#cr-03-lịch-hẹn-có-giờ-kết-thúc) | Lịch hẹn có giờ kết thúc | 5.1 | M | — | **#4 lịch trình** |
| [CR-04](#cr-04-lịch-trình-ngày-cưới-cho-ekip-run-of-show) | Lịch trình ngày cưới cho ekip | 5.1, 5.2 | M | CR-03 | **#4 lịch trình** |
| [CR-05](#cr-05-các-buổi-thuộc-gói--hợp-đồng) | Các buổi thuộc gói / hợp đồng | Các sự kiện lớn | M | — | #4 lịch trình |
| [CR-06](#cr-06-quy-trình-hậu-kỳ-chọn-ảnh--duyệt--bàn-giao) | Hậu kỳ: chọn ảnh → duyệt → bàn giao | 1.2 (Chụp ảnh cưới) | M | CR-02 hoặc độc lập | — |
| [CR-07](#cr-07-checklist-đồ-mang-theo-cho-buổi-chụp) | Checklist đồ mang theo cho buổi chụp | 1.3 CSVC | S | — | #3 giao việc |
| [CR-08](#cr-08-nhắc-hạn-việc) | Nhắc hạn việc | 0. Tổng quan, 1.2 | S | — | #3 giao việc |
| [CR-09](#cr-09-bảng-tải-việc-theo-tuần) | Bảng tải việc theo tuần | 1.1 (Gantt) | M | CR-02 nên có | #3, #4 |
| [CR-10](#cr-10-tiến-độ-từng-hợp-đồng) | Tiến độ từng hợp đồng | 0. Tổng quan | S | CR-02 | — |
| [CR-11](#cr-11-đối-tác-thuê-ngoài--lãi-từng-hợp-đồng) | Đối tác thuê ngoài & lãi từng hợp đồng | 2.2, 3 | M | — | — |
| [CR-12](#cr-12-danh-mục-tùy-chỉnh-của-studio) | Danh mục tùy chỉnh của studio | Thiết lập | S | — | — |
| [CR-13](#cr-13-chia-sẻ-lịch-studio-sang-app-cặp-đôi) | Chia sẻ lịch studio sang app cặp đôi | toàn file | L | CR-01, CR-05 | — |

**Thứ tự đề xuất nếu duyệt hết:** CR-01 → CR-03 → CR-02 → CR-08 → CR-04 → CR-05 → CR-07 → CR-06 → CR-10 → CR-09 → CR-12 → CR-11 → CR-13.
Ba CR đầu giải quyết trực tiếp góp ý #3 và #4 sau buổi demo ("giao việc và lịch trình chưa tối ưu").

**Việc đang dở trong đặc tả có liên quan.** Các mục 🆕 sau chưa làm trong code. Vài CR dựa vào chúng, nên làm cùng lúc sẽ rẻ hơn:
- FN-ADM-CAL-03 sửa / hủy lịch hẹn.
- FN-ADM-STAFF-03 nhân viên tự xem và tick việc.
- FN-ADM-DASH-03 dashboard nhân viên.
- FN-ADM-CRM-02 lịch sử liên hệ.
- FN-ADM-FIN-02 lịch 3 đợt thanh toán.

---

## 2. Đối chiếu Excel ↔ admin-console

| Phần trong Excel | Admin-console hiện có | Khoảng trống cho studio | Thuộc về |
|---|---|---|---|
| **Thiết lập:** ngày các sự kiện | Hợp đồng **không lưu ngày cưới**; "ngày sự kiện" lấy từ lịch hẹn sớm nhất (`ContractShareService`) | Không đếm ngược, không tính hạn theo ngày cưới | Admin → CR-01 |
| **Thiết lập:** danh sách thả xuống | Loại lịch hẹn là chữ tự do, có gợi ý; chức vụ nhân sự là chữ tự do | Không chuẩn hóa vai trò ekip, loại buổi | Admin → CR-12 |
| **0. Tổng quan:** đếm ngược, % tiến độ, chi phí | Dashboard KPI doanh thu toàn studio (FN-ADM-DASH-01) | Không có tiến độ **từng khách / hợp đồng** | Admin → CR-01, CR-10 |
| **1.1:** việc chính + Gantt tuần | Lịch hẹn ngày/tuần/tháng (FN-ADM-CAL-01) | Không thấy ai quá tải, việc nào chồng nhau | Admin → CR-09 |
| **1.2:** 157 việc, hạn tính lùi từ ngày sự kiện | Giao việc tự do: `title, dueDate, notes` (FN-ADM-STAFF-02), **không gắn hợp đồng / lịch hẹn**, không có mẫu | Mỗi hợp đồng phải giao tay từng việc; không biết việc của khách nào | Admin → **CR-02** |
| **1.2:** nhóm "Chụp ảnh cưới" (concept, trang phục, makeup, chọn ảnh, nghiệm thu) | Hợp đồng chỉ có "Xác nhận bàn giao" (FN-ADM-CONTR-02) | Không theo dõi các bước hậu kỳ | Admin → CR-06 |
| **1.3 CSVC:** đồ cần có, ngày cần có, người chuẩn bị | Kho trang phục + giữ lịch (FN-ADM-ASSET-01/03) | Đạo cụ / đồ không thuộc kho (voan, ô, pháo tung, hoa) không có chỗ ghi | Admin → CR-07 |
| **2.2 / 3:** chi phí, nhà cung cấp, công nợ | Phiếu thu/chi, có thể gắn hợp đồng (`PaymentTransaction.contract`) | Không có danh bạ đối tác, không có lãi từng hợp đồng | Admin → CR-11 (phần studio); phần cặp đôi → mobile |
| **4. Khách mời** | — | Không phải việc của studio | Mobile |
| **5.1 Timeline:** giờ từng hoạt động trong ngày | Lịch hẹn chỉ có **giờ bắt đầu**; trùng lịch = trùng đúng giờ | Buổi kéo dài 4–6 giờ vẫn cho xếp người vào giữa | Admin → **CR-03**, CR-04 |
| **5.2 Kịch bản:** tiết mục, MC, đèn, nhạc | — | Ekip phóng sự không có kịch bản / khoảnh khắc cần bắt | Admin → CR-04 (phần ekip); kịch bản đầy đủ → mobile |
| **6. Nhạc cưới** | — | Không liên quan studio | Mobile (hoặc bỏ) |
| Các sự kiện lớn (dạm ngõ, ăn hỏi, tiệc nhà gái/trai…) | Một hợp đồng có thể có nhiều lịch hẹn, nhưng gói **không nói gồm những buổi nào** | Không biết hợp đồng còn buổi nào chưa xếp lịch | Admin → CR-05 |

---

## 3. Các đề xuất

### CR-01. Ngày cưới trên hợp đồng + đếm ngược

- **Lấy ý từ:** sheet *Thiết lập* (mọi ngày đều xoay quanh ngày cưới) và ô "N NGÀY ĐẾN ĐÁM CƯỚI" ở *0. Tổng quan*.
- **Hiện trạng:**
  - Đặc tả FN-ADM-CONTR-02 (v1.1) đã ghi `eventDate` bắt buộc khi tạo hợp đồng, nhưng entity `Contract` chưa có cột này.
  - Trang hợp đồng công khai đang lấy ngày của lịch hẹn sớm nhất. Lịch đó có thể là buổi thử váy, không phải ngày cưới.
- **Đề xuất:**
  - Thêm `weddingDate` vào hợp đồng (migration mới), nhập khi tạo hợp đồng và sửa được khi còn Nháp.
  - Danh sách hợp đồng, thẻ khách và hồ sơ khách hiện "Còn 23 ngày" (hoặc "Đã cưới").
  - Lọc "cưới trong 30 ngày tới".
- **Lợi ích:** mọi tính năng tính hạn (CR-02, CR-05, CR-08) cần một mốc chung. Đây là nền cho các CR khác.
- **Độ lớn:** S.
- **Quyết định:** `[x] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú: làm xong 17/12/2026 (đặc tả v1.2.5). Cột tên `eventDate` theo đặc tả; ngày và địa chỉ khách bắt buộc, hợp đồng chỉ thuê đồ nhập ngày sử dụng đồ. Sửa ngày sau khi tạo làm cùng CR-21; hồ sơ khách (FN-ADM-CRM-02) chưa có màn hình nên chưa hiện ở đó.

### CR-02. Mẫu quy trình công việc theo gói

- **Lấy ý từ:**
  - Sheet *1.2*: 157 việc, hạn là công thức tính lùi từ ngày sự kiện (`=ngày cưới − 90`, `=ngày ăn hỏi − 7`).
  - Mỗi nhóm việc lặp lại một mẫu *Khảo sát → Chốt → Đặt cọc → Thực hiện → Nghiệm thu*.
- **Hiện trạng:**
  - Giao việc (FN-ADM-STAFF-02) là danh sách việc tự do cho từng nhân viên: `title`, `dueDate`, `notes`.
  - Việc không gắn với hợp đồng hay lịch hẹn.
  - Mỗi hợp đồng mới, quản lý phải nhớ và giao tay từng việc. Đây là gốc của góp ý "giao việc chưa tối ưu".
- **Đề xuất:**
  1. **Mẫu quy trình** gắn với gói dịch vụ. Mỗi dòng gồm:
     - tên việc;
     - mốc: số ngày trước hoặc sau ngày cưới, hoặc trước hoặc sau buổi chụp;
     - vai trò mặc định (Sale, Photo, Makeup, Hậu kỳ…).

     Ví dụ gói Pre-wedding:

     | Việc | Mốc | Vai trò |
     |---|---|---|
     | Tư vấn concept, chốt địa điểm | buổi chụp − 14 | Sale |
     | Thử & chốt váy/vest | buổi chụp − 7 | Stylist |
     | Xác nhận lịch với khách | buổi chụp − 2 | Sale |
     | Gửi ảnh gốc cho khách chọn | buổi chụp + 3 | Hậu kỳ |
     | Hậu kỳ ảnh đã chọn | khách chọn + 10 | Hậu kỳ |
     | In album, bàn giao | ngày cưới − 7 | Sale |

  2. **Hợp đồng nhận cọc → tự sinh việc** theo mẫu, hạn tính từ `weddingDate` (CR-01) hoặc ngày buổi chụp.
     - Việc gắn với hợp đồng và khách.
     - Người làm lấy theo vai trò: mặc định là nhân sự được phân công vào lịch hẹn có vai trò đó, nếu không có thì để trống cho quản lý chọn.
  3. **Dời ngày cưới hoặc buổi chụp → hạn của các việc chưa xong dịch theo.**
  4. **Màn "Việc"** lọc được theo khách, người làm, quá hạn, tuần này. Nhân viên thấy "Việc của tôi" kèm tên khách (đi cùng FN-ADM-STAFF-03).
- **Lợi ích:**
  - Không sót việc.
  - Biết việc nào của khách nào.
  - Nhân viên mới làm theo quy trình có sẵn.
- **Câu hỏi cần chốt khi viết đặc tả:**
  - Mẫu gắn theo **gói** hay theo **loại buổi**? (Đề xuất: theo gói, có nút "sao chép từ gói khác".)
  - Có cần việc phụ thuộc nhau ("Hậu kỳ" chỉ mở khi "Khách chọn ảnh" xong) không? (Đề xuất: chưa cần ở bản đầu.)
- **Độ lớn:** L.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-03. Lịch hẹn có giờ kết thúc

- **Lấy ý từ:**
  - Sheet *5.1 Timeline*: các hoạt động có giờ bắt đầu và kết thúc. Ví dụ đón dâu 06:45–09:55, tiệc 12:00–13:30.
  - Một buổi phóng sự cưới kéo dài 5–8 giờ.
- **Hiện trạng:**
  - Lịch hẹn chỉ có `eventTime`. Trùng lịch chỉ khi **trùng đúng giờ bắt đầu**.
  - Cài đặt `booking_slot_minutes` trong đặc tả là một độ dài chung cho mọi loại buổi.
  - Hệ quả: thợ chụp đang ở phóng sự 06:00 vẫn xếp được vào buổi 09:00 cùng ngày.
- **Đề xuất:**
  - Thêm `endTime`. Loại buổi có thời lượng mặc định: Thử váy 1 giờ, Pre-wedding 6 giờ, Phóng sự 8 giờ (sửa được ở CR-12).
  - Trùng lịch khi hai khoảng thời gian giao nhau.
  - Lịch ngày/tuần vẽ khối theo độ dài thật.
  - Tùy chọn: thêm thời gian di chuyển trước/sau.
- **Lợi ích:** chặn xếp trùng thật. Lịch tuần nhìn ra ngay ai rảnh.
- **Độ lớn:** M (gồm sửa kiểm tra trùng, có khóa dòng như hiện tại).
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-04. Lịch trình ngày cưới cho ekip (run-of-show)

- **Lấy ý từ:**
  - *5.1 Timeline*: giờ đón dâu, nhập gia, di chuyển ra khách sạn, lễ, tiệc.
  - *5.2 Kịch bản*: các khoảnh khắc chú rể xuất hiện, trao nhẫn, cắt bánh, rót rượu, ném hoa, cùng ai phụ trách MC, đèn, nhạc.
- **Hiện trạng:** lịch hẹn chỉ có một địa chỉ và một giờ. Ekip phóng sự phải hỏi khách qua Zalo, rồi tự ghi chép.
- **Đề xuất:**
  - Lịch hẹn có thêm danh sách **chặng**. Mỗi chặng gồm giờ, hoạt động, địa điểm, người phụ trách trong ekip và ghi chú. Ví dụ "08:30 · Rước dâu · Nhà gái, 12 Lý Thường Kiệt · Photo chính + Quay".
  - Thêm danh bạ người liên hệ trong ngày: MC, wedding planner, người nhà.
  - Thêm danh sách **khoảnh khắc bắt buộc** lấy từ mẫu của studio.
  - Nhân viên xem trên điện thoại. Quản lý gửi bản lịch trình cho khách qua link công khai để khách xác nhận (dùng lại cơ chế link của FN-PUB-CONTR-01).
- **Lợi ích:** cả ekip làm theo một lịch trình, không sót khoảnh khắc nào. Khách thấy studio chuyên nghiệp.
- **Độ lớn:** M (phần gửi khách xác nhận: +S).
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-05. Các buổi thuộc gói / hợp đồng

- **Lấy ý từ:** sheet *Thiết lập*, "Các sự kiện lớn". Một đám cưới có 5–8 sự kiện (dạm ngõ, ăn hỏi, first look, tiệc nhà gái, vu quy, tiệc nhà trai). Studio thường nhận vài sự kiện trong số đó.
- **Hiện trạng:**
  - Một hợp đồng đã có thể có nhiều lịch hẹn (`Booking.contract`).
  - Gói chỉ có danh sách `features` dạng chữ. Hệ thống không biết hợp đồng gồm mấy buổi, buổi nào đã xếp lịch.
- **Đề xuất:**
  - Gói khai báo **các buổi đi kèm**: loại buổi và số lượng. Ví dụ: 1 Thử váy, 1 Pre-wedding, 1 Phóng sự ăn hỏi, 1 Phóng sự tiệc.
  - Hồ sơ hợp đồng hiện danh sách buổi với trạng thái *Chưa xếp lịch / Đã xếp / Đã xong* và nút "Xếp lịch" điền sẵn loại buổi.
  - Dashboard thêm mục "Hợp đồng còn buổi chưa xếp lịch, cưới trong 30 ngày".
- **Lợi ích:** không quên xếp buổi. Biết khi nào hợp đồng thật sự xong phần chụp.
- **Độ lớn:** M.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-06. Quy trình hậu kỳ: chọn ảnh → duyệt → bàn giao

- **Lấy ý từ:** *1.2*, nhóm Chụp ảnh cưới:
  - "Chọn ảnh + hoàn thiện album với studio" (14 ngày);
  - "Nghiệm thu file mềm, slide & ảnh cứng" (4 ngày).

  Phía cặp đôi coi đây là một chặng dài cần theo dõi.
- **Hiện trạng:** hợp đồng chỉ có một bước "Xác nhận bàn giao" (`deliveredAt`). Studio không biết album nào đang kẹt ở khâu nào.
- **Đề xuất:**
  - Hợp đồng có trạng thái hậu kỳ: *Chờ khách chọn ảnh → Đang hậu kỳ → Chờ khách duyệt → Đang in → Sẵn sàng bàn giao → Đã bàn giao*, mỗi bước ghi ngày.
  - Dashboard thêm mục "Album trễ hạn".
  - Có hai cách làm:
    - **(a)** Coi các bước này là việc trong mẫu của CR-02. Không cần trạng thái riêng, rẻ nhất nếu đã làm CR-02.
    - **(b)** Làm trạng thái riêng trên hợp đồng. Rõ ràng hơn, làm được trước CR-02.
- **Lợi ích:** đây là khâu khách hay phàn nàn nhất (chờ album lâu). Làm cái này thì trả lời được câu hỏi "album của em đến đâu rồi".
- **Độ lớn:** M theo cách (b); S theo cách (a) nếu đã có CR-02.
- **Quyết định:** `[ ] Duyệt (a)  [ ] Duyệt (b)  [ ] Bỏ` — Ghi chú:

### CR-07. Checklist đồ mang theo cho buổi chụp

- **Lấy ý từ:** *1.3 CSVC*, nhóm Chụp ảnh cưới: voan cô dâu, hoa cầm tay, giày thoải mái, ô Nhật, pháo tung, váy, vest. Mỗi món có "ngày cần có" và "người chuẩn bị", tick khi xong.
- **Hiện trạng:** kho chỉ quản lý trang phục cho thuê (FN-ADM-ASSET). Đạo cụ, thiết bị và đồ khách tự mang không có chỗ ghi.
- **Đề xuất:**
  - Mỗi lịch hẹn có checklist: món, ai chuẩn bị (studio hay khách), đã có chưa.
  - Mẫu checklist theo loại buổi. Trang phục đã giữ từ kho tự hiện vào checklist.
  - Nhân viên tick trước khi đi. Món phía khách phải chuẩn bị được gửi kèm tin nhắc lịch.
- **Lợi ích:** không quên đồ khi ra địa điểm. Khách biết cần mang gì.
- **Độ lớn:** S.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-08. Nhắc hạn việc

- **Lấy ý từ:** *1.2*, việc tick xong thì mờ đi, *0. Tổng quan* đếm việc còn lại. Cả file xoay quanh "còn bao nhiêu ngày".
- **Hiện trạng:** chỉ có thông báo khi **được giao** việc (FN-ADM-NOTI-01). Không có nhắc sắp đến hạn hay quá hạn.
- **Đề xuất:**
  - Mỗi sáng gửi thông báo trong app cho người làm: "Hôm nay đến hạn: 3 việc", "Quá hạn: 1 việc".
  - Quản lý nhận bản tổng hợp việc quá hạn của cả studio.
  - Việc trong danh sách có nhãn đỏ khi quá hạn, vàng khi còn ≤ 2 ngày.
- **Lợi ích:** quản lý không phải đi hỏi từng người.
- **Độ lớn:** S (một job chạy hằng ngày, dùng lại bảng thông báo).
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-09. Bảng tải việc theo tuần

- **Lấy ý từ:** *1.1*, lưới Gantt theo tuần tới D-day.
- **Hiện trạng:** lịch hẹn lọc được theo một nhân viên. Không có màn nào xem cả ekip cùng lúc.
- **Đề xuất:**
  - Thêm một màn lưới: hàng là nhân viên, cột là các ngày trong tuần. Mỗi ô hiện số buổi và số việc đến hạn, tô màu khi quá tải.
  - Bấm vào ô xem chi tiết.
  - Khi chọn người cho lịch hẹn, gợi ý người đang ít việc nhất.
- **Lợi ích:** chia việc đều hơn. Đây cũng là phần còn lại của góp ý #3.
- **Độ lớn:** M.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-10. Tiến độ từng hợp đồng

- **Lấy ý từ:** *0. Tổng quan*, % việc xong theo từng sự kiện, kèm chi phí đã chi so với dự kiến.
- **Hiện trạng:** hồ sơ khách có tiến độ thanh toán. Không có tiến độ công việc.
- **Đề xuất:**
  - Thẻ hợp đồng và thẻ Kanban hiện thanh tiến độ: việc xong / tổng việc (từ CR-02), số buổi đã chụp / tổng số buổi (từ CR-05), trạng thái hậu kỳ (từ CR-06).
  - Lọc "hợp đồng có việc trễ".
- **Lợi ích:** quản lý nhìn một màn là biết khách nào đang có rủi ro.
- **Độ lớn:** S (chỉ tổng hợp dữ liệu đã có, sau khi có CR-02).
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-11. Đối tác thuê ngoài & lãi từng hợp đồng

- **Lấy ý từ:**
  - *2.2*: mỗi khoản chi có nhà cung cấp và thanh toán nhiều lần.
  - *3*: công nợ còn phải trả từng nhà cung cấp.

  Studio cũng thuê ngoài: makeup tự do, quay phim, in album, địa điểm chụp.
- **Hiện trạng:** phiếu chi gắn được hợp đồng (`PaymentTransaction.contract`), nhưng không có đối tác và không có báo cáo lãi.
- **Đề xuất:**
  - Danh bạ đối tác: tên, dịch vụ, số điện thoại, tài khoản ngân hàng.
  - Phiếu chi chọn đối tác.
  - Hồ sơ hợp đồng hiện **Doanh thu − Chi phí = Lãi gộp**.
  - Báo cáo công nợ phải trả theo đối tác.
- **Lợi ích:** biết gói nào thật sự có lãi. Trả đối tác không sót.
- **Độ lớn:** M.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-12. Danh mục tùy chỉnh của studio

- **Lấy ý từ:** sheet *Thiết lập*, danh sách thả xuống người dùng tự sửa (sự kiện, hạng mục, người phụ trách).
- **Hiện trạng:** loại lịch hẹn là chữ tự do (gợi ý cố định), chức vụ nhân sự cũng là chữ tự do. Vì vậy không lọc hay thống kê được theo vai trò.
- **Đề xuất:**
  - *Cài đặt → Danh mục* gồm:
    - **Loại buổi**, kèm thời lượng mặc định cho CR-03;
    - **Vai trò ekip** (Photo chính, Photo phụ, Quay, Makeup, Stylist, Hậu kỳ, Sale), dùng cho CR-02, CR-04;
    - **Nhóm chi phí**.
  - Nhân sự chọn một hoặc nhiều vai trò.
- **Lợi ích:** mỗi studio gọi tên theo cách của mình, dữ liệu vẫn thống kê được.
- **Độ lớn:** S.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-13. Chia sẻ lịch studio sang app cặp đôi

- **Lấy ý từ:** cả file. Cặp đôi đang tự ghi lại các mốc của studio (ngày chụp, chọn ảnh, nghiệm thu album) vào kế hoạch của mình.
- **Hiện trạng:** app WedPlanner và admin dùng chung DB, nhưng lịch hẹn và tiến độ của studio không hiện trong app.
- **Đề xuất:** khi số điện thoại hoặc email của khách khớp tài khoản WedPlanner (và khách đồng ý), các buổi hẹn, việc khách cần làm (chọn ảnh, duyệt album) và trạng thái hậu kỳ hiện trong kế hoạch của cặp đôi.
- **Lợi ích:** đây là điểm khác biệt của sản phẩm so với dùng Excel và Zalo. Khách ít hỏi lại hơn.
- **Rủi ro:** liên quan quyền riêng tư và ghép tài khoản. Nên làm sau cùng, cần thiết kế riêng.
- **Độ lớn:** L.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Để sau` — Ghi chú:

---

## 4. Không đề xuất cho admin-console

| Phần trong Excel | Lý do |
|---|---|
| Khách mời, xếp bàn, điểm đón | Việc của cặp đôi → phụ lục mobile |
| Ngân sách theo người chi (bố mẹ CD/CR) | Việc của gia đình → phụ lục mobile |
| Sính lễ, tráp, xe hoa, hội trường, ăn uống | Ngoài dịch vụ của studio ảnh |
| Danh sách nhạc cưới | Không liên quan studio |
| Kịch bản hội trường đầy đủ (MC, đèn, LED) | Studio chỉ cần phần khoảnh khắc cần chụp (đã có trong CR-04) |

---

## Phụ lục: gợi ý cho app mobile (WedPlanner)

Chỉ liệt kê để tham khảo. Muốn làm thì cần đề xuất riêng.

| Excel | App hiện có (entity) | Khoảng trống |
|---|---|---|
| Ngày các sự kiện | `WeddingPlan.weddingDate`, `engagementDate` | Chỉ có 2 ngày; Excel có 5–8 sự kiện |
| 157 việc, hạng mục, người phụ trách | `PlanTask`: `title, dueDate, monthGroup, completed` | Không có sự kiện, hạng mục, người phụ trách (CD/CR/bố mẹ); checklist mặc định ít việc (FN-PLAN-01) |
| Danh mục CSVC | — | Chưa có |
| Chi phí theo hạng mục | `BudgetItem`: `categoryName, estimatedAmount, actualAmount, status` | Không có người chi, nhà cung cấp, thanh toán nhiều lần |
| Đơn vị cung cấp, công nợ | Báo giá vendor (FN-VND) | Không tổng hợp công nợ theo nhà cung cấp |
| Khách mời | `Guest`: `name, phone, groupName, status, notes, tableNumber` | Không có: mời cho tiệc nào, khách của ai, thiệp online/offline, đã gửi lời mời, trạng thái "Xem xét", điểm đón |
| Timeline, kịch bản, nhạc | — | Chưa có |
| Tổng quan (đếm ngược, %) | `completedPercentage` (FN-PLAN-02) | Chưa có tiến độ theo sự kiện, chưa có biểu đồ chi phí |
