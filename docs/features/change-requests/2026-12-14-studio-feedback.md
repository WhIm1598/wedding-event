# Đề xuất thay đổi từ góp ý của studio (13–15/12/2026)

> **Trạng thái:** chờ PO duyệt · **Ngày:** 2026-12-15 · **Cập nhật:** 2026-12-17 (CR-22 đổi sang phân quyền theo từng tài khoản)
> **Nguồn:** `docs/templates/Chang_Request_15-12-2026.docx` (thay cho bản 14-12): 10 yêu cầu ngày 13/12 và 5 góp ý ngày 15/12, kèm comment ưu tiên của người gửi.
> **Thay đổi so với bản trước:** thêm CR-28 (bảng thu chi trên điện thoại); sửa cột ưu tiên của YC 1, 2, 3, 5, 6 (bản trước ghép nhầm comment với yêu cầu); bản 15/12 ghi nhóm góp ý thứ hai là ngày 15/12 thay vì 14/12. Sau khi rà soát đối chiếu code (16/12): CR-26 chặn nhân viên tự duyệt; CR-22 thêm thông báo theo người nhận và tách quyền thu chi của Leader; CR-21 lấy phiếu thu qua hồ sơ hợp đồng; thu gọn CR-14, CR-18, CR-20; sửa file mẫu CR-19; CR-24 bắt buộc SĐT. Ngày 17/12: CR-22 bỏ ba vai trò cố định, chuyển sang bật/tắt quyền theo từng tài khoản và gộp CR-23; Leader được tạo, sửa hợp đồng; đã làm CR-20, CR-24, CR-26, CR-28.
> **Phạm vi:** admin-console (web quản lý studio). Không đổi app WedPlanner, trừ chỗ ghi rõ.
> **Liên quan:** [`2026-12-wedding-master-plan.md`](2026-12-wedding-master-plan.md) (CR-01 … CR-13). Các CR trong tài liệu này đánh số tiếp từ **CR-14**. Yêu cầu nào đã có CR cũ thì chỉ dẫn chiếu sang, không viết lại.

**Cách duyệt:** mỗi CR có một ô `Quyết định`. Đánh `[x]` vào một lựa chọn và ghi chú nếu cần. CR được duyệt sẽ được viết vào `detailed_functional_specification.md` (mã `FN-…`) trước khi làm.

**Độ lớn:** S ≈ 1–2 ngày · M ≈ 3–5 ngày · L ≈ 1–2 tuần. Đã tính backend, test, web và dữ liệu demo (mock).

Mỗi CR ghi:
- **Hiện tại:** hệ thống đang chạy thế nào (đã kiểm tra trong code).
- **Sau thay đổi:** sẽ chạy thế nào.

---

## 1. Tóm tắt

| CR | Yêu cầu gốc | Tên | Ưu tiên (theo comment) | Độ lớn | Phụ thuộc |
|---|---|---|---|---|---|
| [CR-01](2026-12-wedding-master-plan.md#cr-01-ngày-cưới-trên-hợp-đồng--đếm-ngược) | YC 1 | Ngày cưới trên hợp đồng + đếm ngược *(CR cũ)* | Bình thường ("xong thì note tại đây") | S | — |
| [CR-14](#cr-14-một-hợp-đồng-gồm-nhiều-gói) | YC 2 | Một hợp đồng gồm nhiều gói | **Quan trọng** | M | — |
| [CR-15](#cr-15-lịch-trình-của-hợp-đồng-ngày-lễ--các-ngày-phụ) | YC 3 | Lịch trình của hợp đồng (ngày lễ + các ngày phụ) | Bình thường ("xong thì note") | M | CR-01 |
| [CR-16](#cr-16-dữ-liệu-demo-dựng-từ-file-mẫu) | YC 4 | Dữ liệu demo dựng từ file mẫu | Bình thường | S | CR-01, CR-14, CR-15 |
| [CR-17](#cr-17-danh-bạ-nhà-cung-cấp) | YC 5 | Danh bạ nhà cung cấp | Không quan trọng lắm | M | — |
| [CR-18](#cr-18-cô-dâu-chú-rể-theo-dõi-lịch-trình--thanh-toán) | YC 6 | Cô dâu chú rể theo dõi lịch trình và thanh toán | **Quan trọng** | M | CR-15 |
| [CR-19](#cr-19-nhập-kho-từ-file-excel--csv) | YC 7 | Nhập kho từ file Excel / CSV | Không quan trọng lắm | S–M | — |
| [CR-20](#cr-20-sửa-gói-dịch-vụ) | YC 8 | Sửa gói dịch vụ | Cao (đang phải xóa rồi tạo lại) | S | — |
| [CR-21](#cr-21-chi-tiết-hợp-đồng-sửa-thông-tin--tiến-trình-thanh-toán) | YC 9 | Chi tiết hợp đồng: sửa thông tin + tiến trình thanh toán | Cao | M | — |
| [CR-22](#cr-22-phân-quyền-linh-động-theo-từng-tài-khoản) | YC 10 | Phân quyền linh động theo từng tài khoản (mẫu Leader, Nhân viên) | Cao | M + S–M | CR-24, CR-26 |
| [CR-23](#cr-23-tùy-chỉnh-quyền-cho-từng-tài-khoản-đã-gộp-vào-cr-22) | YC 10 | Tùy chỉnh quyền cho từng tài khoản | *Đã gộp vào CR-22* | — | — |
| [CR-24](#cr-24-gộp-nhân-sự-và-tài-khoản-đăng-nhập) | 15/12 #1 | Gộp nhân sự và tài khoản đăng nhập | Cao | S | — |
| [CR-25](#cr-25-pipeline-khách-gắn-hợp-đồng-và-người-phụ-trách) | 15/12 #2 | Pipeline khách gắn hợp đồng và người phụ trách | Cao | M | CR-24 |
| [CR-26](#cr-26-lỗi-lịch-nhân-viên-tạo-không-hiện-trên-lịch-của-họ) | 15/12 #3 | **Lỗi:** lịch nhân viên tạo không hiện trên lịch của họ | **Cao (lỗi)** | S | CR-24 |
| [CR-27](#cr-27-lịch-sử-dụng-sản-phẩm-trang-phục-thiết-bị) | 15/12 #4 | Lịch sử dụng sản phẩm (trang phục, thiết bị) | Cao | M | CR-22 (phần duyệt) |
| [CR-28](#cr-28-bảng-thu-chi-hiển-thị-gọn-trên-điện-thoại) | 15/12 #5 | Bảng thu chi hiển thị gọn trên điện thoại | Cao (đang dùng) | S | — |

**Thứ tự đề xuất:**

1. **Đợt 1, sửa lỗi và chỗ dùng hằng ngày:** CR-26 → CR-28 → CR-24 → CR-20 → CR-22.
2. **Đợt 2, hợp đồng:** CR-01 → CR-14 → CR-21 → CR-15.
3. **Đợt 3:** CR-27 → CR-18 → CR-25 → CR-16. *(17/12: CR-27 lên đầu, vì chặn trùng váy cần màn hình giữ đồ.)*
4. **Sau cùng:** CR-17 → CR-19.

Lý do:
- CR-26 là lỗi đang gặp. CR-28 là lỗi hiển thị nhỏ, sửa nhanh.
- CR-24 và CR-22 là nền cho chuyện "ai làm gì, ai thấy gì" mà nhiều CR sau dựa vào.
- CR-14 được đánh dấu quan trọng. Nên làm cùng CR-21, vì cả hai cùng sửa màn hợp đồng. CR-01 đi trước vì CR-14, CR-15 và CR-18 đều cần ngày cưới.
- CR-18 được đánh dấu quan trọng, nhưng cần CR-15 (lịch trình) có trước, nên đứng ở đợt 3.
- CR-17 và CR-19 được đánh dấu "không quan trọng lắm".

---

## 2. Các đề xuất

### CR-01 (đã có). Ngày cưới trên hợp đồng + đếm ngược — *Yêu cầu 1*

- **Nội dung đã viết trong** [CR-01 của tài liệu 12/12](2026-12-wedding-master-plan.md#cr-01-ngày-cưới-trên-hợp-đồng--đếm-ngược).
- **Bổ sung từ yêu cầu lần này:** ngày diễn ra còn dùng để lên **timeline dự kiến các việc cần làm** cho ngày cưới. Phần timeline này là CR-02 cũ (mẫu quy trình công việc theo gói, hạn tính lùi từ ngày cưới).
- **Comment của người gửi:** "Xong thì có thể note tại đây". Làm xong thì ghi chú kết quả vào mục này. CR-01 vẫn đi đầu đợt 2, vì CR-14, CR-15 và CR-18 đều cần ngày cưới.
- **Quyết định:** duyệt ở tài liệu 12/12. Làm xong 17/12/2026 (đặc tả v1.2.5): ngày cưới và địa chỉ bắt buộc khi tạo hợp đồng, đếm ngược ở danh sách hợp đồng và thẻ khách, lọc "Cưới trong 30 ngày tới". Phần timeline (CR-02) để sau đợt 2.

### CR-14. Một hợp đồng gồm nhiều gói

- **Yêu cầu gốc (YC 2):**
  - Khi tạo hợp đồng, thêm được nhiều gói. Ví dụ "chụp pre-wedding + ngày cưới", hoặc "full tiệc + chụp hình + thuê váy vest".
  - Tổng tiền bằng tổng các gói đã chọn.
- **Hiện tại:**
  - Hợp đồng chỉ gắn **một** gói (`contracts.service_package_id`), kèm tên gói chụp lại lúc ký (`package_name`).
  - Form "Tạo hợp đồng" có một ô chọn gói và một ô tổng tiền nhập tay.
  - Muốn bán nhiều dịch vụ, studio phải tạo một gói "combo" riêng hoặc làm nhiều hợp đồng.
  - Bản in A4, trang hợp đồng gửi khách và danh sách hợp đồng đều chỉ in một tên gói.
- **Sau thay đổi:**
  - **Bảng mới `contract_items`** (migration mới), mỗi dòng gồm: gói, tên gói chụp lại lúc ký, đơn giá. Thành tiền của dòng chính là đơn giá.
  - **Form tạo hợp đồng:**
    - Danh sách dòng gói, có nút "+ Thêm gói" và "×" để bỏ một dòng.
    - Đơn giá điền sẵn từ giá gói (hoặc giá khuyến mãi). Được sửa đơn giá trên từng dòng, nên giảm giá thì sửa thẳng vào đơn giá.
    - **Tổng tiền tự cộng** từ các dòng, không nhập tay.
  - **Bản in A4 và trang gửi khách:** thêm bảng "Hạng mục dịch vụ" liệt kê từng gói, tính năng của gói, đơn giá và thành tiền.
  - **Danh sách hợp đồng:** hiện gói đầu tiên kèm "+2 gói".
  - **Hợp đồng cũ:** migration chuyển mỗi hợp đồng thành một dòng. Bản in cũ không đổi nội dung.
  - **Lịch hẹn tạo từ hợp đồng:** chọn gói trong các gói của hợp đồng đó.
- **Ảnh hưởng:**
  - API tạo và xem hợp đồng: thay `servicePackageId` bằng `items: [{ servicePackageId, unitPrice }]`. Không cần giữ trường cũ, vì chỉ web trong cùng repo gọi API này.
  - Dashboard doanh thu không đổi, vì vẫn tính theo `totalAmount`.
  - App mobile không đọc hợp đồng studio, nên không ảnh hưởng.
- **Độ lớn:** M.
- **Quyết định:** `[x] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú: làm xong 17/12/2026 (đặc tả v1.2.6). Mỗi dòng chỉ có một cột "Thành tiền", vì không có số lượng nên đơn giá và thành tiền luôn bằng nhau.

### CR-15. Lịch trình của hợp đồng (ngày lễ + các ngày phụ)

- **Yêu cầu gốc (YC 3):** link hợp đồng vào lịch trình, gồm ngày diễn ra lễ và các ngày phụ như chụp pre-wedding, thử váy vest.
- **Hiện tại:**
  - Lịch hẹn **có thể** gắn hợp đồng, nhưng chỉ làm được từ phía lịch: trong form "Tạo lịch hẹn" chọn một hợp đồng thì tự điền tên khách, SĐT và gói.
  - Từ phía hợp đồng thì không thấy hợp đồng có những buổi nào, cũng không có nút xếp lịch.
  - Trên lịch, ô lịch hẹn không cho biết thuộc hợp đồng nào.
  - Hợp đồng chưa lưu ngày cưới (xem CR-01).
- **Sau thay đổi:**
  - **Hồ sơ hợp đồng (CR-21) có tab "Lịch trình":**
    - Danh sách các buổi của hợp đồng theo thứ tự ngày, mỗi buổi có loại, ngày giờ, địa điểm, nhân sự và trạng thái.
    - Dòng đầu luôn là **Ngày cưới** (từ CR-01), đánh dấu "Ngày chính".
    - Nút **"+ Thêm buổi"** mở form tạo lịch hẹn, điền sẵn hợp đồng, khách và gói. Chọn loại: Thử váy/vest, Chụp pre-wedding, Lễ ăn hỏi, Ngày cưới…
    - Đếm ngược "Còn N ngày" đến ngày cưới.
  - **Trên lịch (tháng/tuần/danh sách):**
    - Lịch hẹn thuộc hợp đồng hiện mã `HD-xxx`, bấm vào thì mở hồ sơ hợp đồng.
    - Ngày cưới của mọi hợp đồng hiện thành mốc riêng (màu khác), kể cả khi chưa xếp ekip.
  - **Gói khai báo trước các buổi đi kèm** (CR-05 cũ) là phần mở rộng tùy chọn. CR-15 làm được trước, không cần CR-05.
- **Ảnh hưởng:**
  - Thêm `GET /contracts/{id}` trả kèm `bookings` (đi cùng CR-21).
  - Lịch trả thêm `contractNumber` và các mốc ngày cưới.
  - Không đổi cách kiểm tra trùng lịch.
- **Độ lớn:** M.
- **Quyết định:** `[x] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú: làm xong 17/12/2026 (đặc tả v1.2.8). Người không có quyền "Xem lịch toàn studio" chỉ thấy các buổi của mình trong tab Lịch trình, nhưng thấy ngày cưới của mọi hợp đồng (như danh sách hợp đồng hiện nay).

### CR-16. Dữ liệu demo dựng từ file mẫu

- **Yêu cầu gốc (YC 4):** AI đọc một file dự án mẫu rồi điền thử một dự án dummy lên trang.
- **Hiện tại:**
  - Chế độ demo (`npm run dev`, không cần backend) có dữ liệu mẫu cố định trong `src/api/mock/db.ts`.
  - Bản deploy demo dùng dữ liệu nhập tay.
  - File mẫu `wedding-master-plan` (Excel của cặp đôi) đã được chuyển thành `docs/templates/wedding-master-plan.md`.
- **Sau thay đổi:**
  - Đây là việc **dựng dữ liệu một lần**, không phải tính năng mới. AI không chạy bên trong app.
  - Từ file mẫu, dựng một "dự án" hoàn chỉnh: khách hàng → hợp đồng nhiều gói (CR-14) có ngày cưới (CR-01) → các buổi chụp và thử đồ (CR-15) → phiếu thu theo đợt → trang phục đã giữ → việc giao cho nhân sự.
  - Dữ liệu đưa vào **cả hai nơi**: dữ liệu mock của web và một script SQL hoặc API để nạp vào bản deploy demo. Script nạp lại được và không đụng dữ liệu thật.
- **Cần PO xác nhận:** "file dự án mẫu" là file Excel master plan đã có, hay là một hợp đồng hoặc dự án thật khác của studio? Nếu là file khác, xin gửi kèm.
- **Độ lớn:** S. Nên làm sau CR-01, CR-14 và CR-15 để demo được đủ tính năng mới.
- **Quyết định:** `[x] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú: chủ dự án chốt 18/12/2026: dùng file Excel master plan đã có. Làm xong 18/12/2026, không đổi đặc tả hay database. Dự án mẫu "Ngọc Anh & Minh Đức" (cưới hai nhà cách nhau 37 ngày, 4 gói theo chi phí studio trong file mẫu, các buổi tính lùi từ ngày cưới như file). Web demo: có sẵn trong `mock/db.ts`, đang ở giữa dự án (cưới sau 40 ngày, 3 buổi đã xong, đã trả 2/3 đợt). Bản deploy: `deploy/demo-project.py` nạp qua API (mục 6 của `deploy/README.md`), dự án mới bắt đầu (cưới sau 100 ngày, mới cọc). Chọn API thay vì SQL để dữ liệu đi qua đúng quy tắc của app và không phụ thuộc cấu trúc bảng. Các gói mẫu được tạo ở trạng thái tắt để không hiện trên app mobile.

### CR-17. Danh bạ nhà cung cấp

- **Yêu cầu gốc (YC 5):** một chức năng lớn mới, danh sách nhà cung cấp (địa điểm chụp, nhà hàng, đơn vị chụp ảnh, makeup…) gồm tên đơn vị và giá tiền.
- **Hiện tại:**
  - Chưa có.
  - Phiếu chi chỉ có ô ghi chú chữ, không chọn được nhà cung cấp.
  - CR-11 cũ (đối tác thuê ngoài và lãi từng hợp đồng) có đề xuất danh bạ đối tác, nhưng mục đích chính của CR-11 là tính chi phí và công nợ.
- **Sau thay đổi:**
  - **Menu mới "Nhà cung cấp"**:
    - Danh sách lọc theo loại: Địa điểm chụp, Nhà hàng/Tiệc, Chụp ảnh/Quay phim, Makeup, Hoa/Trang trí, Khác.
    - Tìm theo tên hoặc khu vực.
  - **Mỗi nhà cung cấp gồm:**
    - tên đơn vị, loại, người liên hệ, SĐT, Zalo, địa chỉ hoặc khu vực, link (Facebook, Maps), ghi chú, đánh giá nội bộ (1–5);
    - **bảng giá**: nhiều dòng, mỗi dòng có tên dịch vụ, giá (VND) và đơn vị tính (/buổi, /người, /bàn…).
  - Dữ liệu riêng của từng studio, như mọi bảng khác (ADR-0001).
  - **Gắn với nơi khác:**
    - Lịch hẹn chọn được "Địa điểm" từ danh bạ, tự điền địa chỉ.
    - Phiếu chi chọn được nhà cung cấp. Đây là bước đầu của CR-11; báo cáo lãi và công nợ vẫn nằm ở CR-11.
  - **Quyền:** Quản lý và Leader thêm, sửa. Nhân viên chỉ xem.
- **Ngoài phạm vi:** không dính tới "vendor" trên app WedPlanner. Vendor app là nhà cung cấp bán cho cặp đôi, còn danh bạ này là sổ riêng của studio.
- **Độ lớn:** M (bảng mới, CRUD, màn danh sách và chi tiết, mock).
- **Quyết định:** `[x] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú: chủ dự án cho làm 18/12/2026. Làm xong 18/12/2026 (đặc tả v1.2.12, FN-ADM-SUP-01, migration V28). Quyền mới "Thêm, sửa, xóa nhà cung cấp" (`SUPPLIER_MANAGE`, có trong mẫu Leader). Có thêm **xóa** nhà cung cấp (nhập nhầm); phiếu chi cũ giữ nguyên, chỉ bỏ liên kết. "Link (Facebook, Maps)" là tối đa 3 link. Lọc và tìm làm trên trang. Lịch hẹn chỉ chép địa chỉ từ danh bạ, không lưu liên kết, nên sửa danh bạ sau đó không đổi lịch đã tạo. Chỉ phiếu chi gắn được nhà cung cấp. Trong code gọi là `Supplier` để khỏi lẫn với vendor của app WedPlanner.

### CR-18. Cô dâu chú rể theo dõi lịch trình & thanh toán

- **Yêu cầu gốc (YC 6):** cô dâu chú rể theo dõi được timeline và lộ trình thanh toán, qua Zalo hoặc qua một tài khoản khách riêng chỉ xem được hai thứ đó.
- **Hiện tại:**
  - Studio gửi được **link hợp đồng công khai** qua Zalo (FN-PUB-CONTR-01). Khách mở link không cần đăng nhập, xem, tải PDF và bấm đồng ý hợp đồng.
  - Link có hạn dùng và thu hồi được.
  - Trang đó chỉ có nội dung hợp đồng, không có lịch trình hay tiến trình thanh toán.
  - Không có tài khoản cho khách trên web admin.
- **Sau thay đổi (đề xuất cách a):**
  - Mở rộng trang công khai sẵn có thành **"Trang theo dõi của khách"**, dùng chung link đang gửi qua Zalo:
    - **Lịch trình:** ngày cưới, đếm ngược, các buổi đã xếp (ngày, giờ, địa điểm, loại buổi). Không hiện tên nhân sự nội bộ.
    - **Thanh toán:** tổng hợp đồng, đã trả, còn lại, các đợt kèm hạn và trạng thái *Đã trả / Sắp đến hạn / Quá hạn*.
    - **Hợp đồng:** xem và tải như hiện nay.
  - Khi lịch đổi, studio bấm "Gửi lại Zalo" để khách xem bản mới.
- **Các cách khác đã cân nhắc:**
  - **(b) Tài khoản khách** đăng nhập web admin với vai trò chỉ xem. Phải làm thêm đăng nhập, quên mật khẩu, cấp tài khoản cho từng khách và chặn quyền rất kỹ. Lớn hơn khoảng gấp đôi, trong khi khách ít muốn nhớ mật khẩu.
  - **(c) Hiện trong app WedPlanner** (CR-13 cũ). Tốt nhất về lâu dài, nhưng cần ghép tài khoản và chờ app mobile mở lại.
- **Độ lớn:** M với cách (a). Phần thanh toán theo đợt cần FN-ADM-FIN-02 (lịch 3 đợt, chưa làm); nếu chưa có thì chỉ hiện tổng đã trả và còn lại.
- **Quyết định:** `[x] Duyệt (a) link Zalo  [ ] Duyệt (b) tài khoản khách  [ ] Để sau` — Ghi chú: chủ dự án chốt 18/12/2026. Làm xong 18/12/2026 (đặc tả v1.2.10). Trang lấy dữ liệu mới mỗi lần mở, nên lịch đổi thì khách chỉ cần mở lại link, không phải gửi lại Zalo. Chưa có hạn từng đợt (FN-ADM-FIN-02), nên trạng thái đợt là Đã trả / Trả một phần / Chưa trả, chưa có "Sắp đến hạn / Quá hạn".

### CR-19. Nhập kho từ file Excel / CSV

- **Yêu cầu gốc (YC 7):** nhập dữ liệu sản phẩm từ file Excel hoặc CSV vào mục kho và sản phẩm.
- **Hiện tại:**
  - Kho chỉ thêm được **từng món một**: mã, tên, loại (Váy / Vest / Thiết bị), size, số ngày giặt hấp.
  - Không có nhập theo file.
- **Sau thay đổi:**
  - **Trang Kho có nút "Nhập từ file"**:
    1. Tải **file mẫu** gồm các cột: mã (dạng `VAY-001`, như khi thêm tay), tên, loại (Váy / Vest / Thiết bị), size, số ngày giặt hấp. Kho không có trường ghi chú nên file mẫu không có cột này.
    2. Chọn file và xem trước. Từng dòng hiện *Hợp lệ / Lỗi (lý do) / Trùng mã → bỏ qua hoặc cập nhật*.
    3. Bấm "Nhập", hệ thống báo đã thêm, cập nhật và bỏ qua bao nhiêu dòng.
  - Không nhập dòng lỗi. Tối đa 1.000 dòng một lần.
  - Chỉ Quản lý và Leader được nhập.
- **Lựa chọn định dạng:**
  - **CSV** (Excel có "Lưu thành CSV UTF-8"): không cần thêm thư viện. Đề xuất làm trước.
  - **.xlsx trực tiếp:** cần thêm một thư viện đọc Excel (thay đổi dependency, phải được duyệt riêng). Khoảng +S.
- **Độ lớn:** S (chỉ CSV) · M (cả .xlsx).
- **Quyết định:** `[ ] Duyệt CSV  [x] Duyệt CSV + .xlsx  [ ] Bỏ` — Ghi chú: chủ dự án chốt 18/12/2026, đồng ý thêm thư viện đọc Excel. Làm xong 19/12/2026 (đặc tả v1.2.13, FN-ADM-ASSET-05, không đổi database). Thư viện `org.dhatim:fastexcel-reader` (nhỏ, chỉ đọc). Quyền dùng lại "Thêm món" (`ASSET_CREATE`: Quản lý và mẫu Leader). File đọc ở backend để quy tắc giống hệt thêm tay; cột đọc theo thứ tự trong file mẫu. Cập nhật món trùng mã chỉ đổi tên, size, số ngày giặt hấp; loại khác thì báo lỗi, không đổi loại qua file. Số ngày giặt hấp bắt buộc. File Excel nhiều sheet: mặc định đọc gộp mọi sheet đúng mẫu (tiêu đề bắt đầu Mã, Tên, Loại), người dùng tick chọn sheet khác (chủ dự án chốt 19/12/2026). Bản demo không có backend chỉ đọc CSV.

### CR-20. Sửa gói dịch vụ

- **Yêu cầu gốc (YC 8):** cho sửa thông tin gói dịch vụ. Hiện không bấm vào gói đã tạo được, không sửa được giá, nên phải xóa rồi tạo lại.
- **Hiện tại:**
  - Gói chỉ có **Tạo mới** và **Bật/Tắt**.
  - Backend chưa có API sửa. Đặc tả đã ghi `PUT /packages/{id}` là việc *(v1.1)* nhưng chưa làm.
  - Thẻ gói trên web không bấm được.
- **Sau thay đổi:**
  - **Bấm vào thẻ gói → form sửa** với các ô như khi tạo: tên, loại, giá, giá khuyến mãi, mô tả, danh sách tính năng.
  - Lưu bằng `PUT /api/v1/admin/packages/{id}`.
  - **Hợp đồng đã ký không đổi:** hợp đồng giữ tên gói và giá tại lúc ký, vì đã chụp lại khi ký. Chỉ hợp đồng **tạo sau** mới lấy giá mới.
  - **Lịch sử đổi giá** không làm riêng ở CR này. Đặc tả ghi đổi giá vào nhật ký thao tác chung (§3.2, chưa làm), nên sẽ có khi làm §3.2. Hợp đồng cũ đã giữ giá lúc ký nên không bị ảnh hưởng.
  - **Xóa gói:** chỉ xóa được gói chưa dùng trong hợp đồng hay lịch hẹn nào. Gói đã dùng thì chỉ Tắt.
  - Chỉ **Quản lý** được sửa. Sau CR-22, Quản lý có thể trao quyền này cho từng người; mẫu Leader không có sẵn.
- **Độ lớn:** S.
- **Tình trạng:** Đã làm (2026-12-17, đặc tả v1.2.2): sửa tên, loại, giá, danh sách tính năng; xóa gói chưa dùng. Form chưa có giá khuyến mãi và mô tả, vì form tạo gói hiện nay cũng chưa có hai ô này.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-21. Chi tiết hợp đồng: sửa thông tin + tiến trình thanh toán

- **Yêu cầu gốc (YC 9):** bấm vào từng hợp đồng để mở popup, điều chỉnh thông tin và xem tiến trình thanh toán.
- **Hiện tại:**
  - Danh sách hợp đồng là một bảng. Mỗi dòng chỉ có hai nút **Xuất hợp đồng** và **Bàn giao**. Bấm vào dòng không làm gì.
  - Không có API xem chi tiết hay sửa hợp đồng. Đặc tả có `PUT /contracts/{id}` và hủy hợp đồng ở mức *(v1.1)*, chưa làm.
  - Tiến trình thanh toán chỉ có ba con số: tổng, đã trả, còn lại.
- **Sau thay đổi:**
  - **Bấm vào dòng hợp đồng → bảng chi tiết trượt từ bên phải**, gồm 4 tab:
    1. **Thông tin:** khách, SĐT, địa chỉ, ngày cưới, các gói (CR-14), ghi chú, trạng thái, link công khai (đã gửi, đã xem, đã đồng ý).
    2. **Thanh toán:** thanh tiến độ "Đã trả 13.500.000 / 45.000.000 (30%)", danh sách phiếu thu của hợp đồng (ngày, số tiền, người ghi), nút **"Ghi thu"** điền sẵn hợp đồng. Danh sách phiếu thu trả kèm trong `GET /contracts/{id}`, nên Leader xem được mà không cần vào API thu chi (hiện chưa có API nào lấy phiếu thu theo hợp đồng). Khi có FN-ADM-FIN-02 thì thêm các đợt và hạn của từng đợt.
    3. **Lịch trình:** các buổi của hợp đồng (CR-15).
    4. **Lịch sử:** các lần sửa và thu tiền.
  - **Sửa thông tin**, theo trạng thái hợp đồng:

    | Trạng thái | Được sửa |
    |---|---|
    | Nháp | Tất cả |
    | Đã cọc / Đang thực hiện | Ngày cưới, địa chỉ, ghi chú, SĐT. **Gói và tiền bị khóa**, vì đã có hiệu lực. Muốn đổi thì hủy và lập hợp đồng mới, hoặc làm phụ lục (để sau) |
    | Hoàn thành / Đã hủy | Chỉ xem |

    Mỗi lần sửa ghi người sửa và thời điểm. Nếu hợp đồng đã gửi link cho khách, hiện nhắc "Gửi lại link cho khách".
  - **Quyền:** mọi tài khoản xem được hợp đồng như hiện nay. Sửa, hủy và "Ghi thu" cần quyền tương ứng ở CR-22; mẫu Leader có sẵn quyền sửa (gồm cả tiền và gói khi còn Nháp) và ghi thu.
- **Độ lớn:** M.
- **Quyết định:** `[x] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú: chủ dự án chốt 17/12/2026: **không khóa gói sau khi cọc**, khách đổi lên hoặc xuống gói đều được khi hợp đồng chưa Hoàn thành / Đã hủy (thay cho dòng "Gói và tiền bị khóa" ở bảng trên). Làm xong 17/12/2026 (đặc tả v1.2.7), gồm cả hủy hợp đồng và hoàn tiền. Tab Lịch trình làm ở CR-15. Link công khai hiện "đã gửi" và "đã đồng ý"; chưa ghi nhận "đã xem". Quyền hủy tắt trong mẫu Leader, chờ PO.

### CR-22. Phân quyền linh động theo từng tài khoản

- **Yêu cầu gốc (YC 10, trao đổi ngày 14/12, làm rõ ngày 17/12):**
  - "Cho phép quản lý tùy chỉnh phân quyền cho các tài khoản dưới quyền."
  - **Làm rõ 17/12:** Leader **được** tạo và sửa hợp đồng. Leader **không** được tạo, sửa hay bật/tắt gói dịch vụ; quyền đó của Quản lý.
  - **Làm rõ 17/12:** bật/tắt tạo, sửa, xóa một cách linh động. Có bao nhiêu vai trò không quan trọng, quan trọng là **từng người được trao quyền đến đâu**.
  - **Cách làm việc:** sale nhận thông tin khách, địa điểm và yêu cầu, rồi chuyển cho một team. Leader của team lên timeline hoặc kịch bản và tự xử lý sự cố. Nhân viên đề xuất (lịch hẹn, lịch dùng đồ) thì Leader xem lại và **duyệt**.
- **Hiện tại:**
  - Quyền gắn cứng vào hai vai trò: **Quản lý** (`ROLE_ADMIN`) làm được mọi thứ, **Nhân viên** (`ROLE_STAFF`) theo một bảng cố định (đặc tả §1.5).
  - Muốn cho một nhân viên tạo hợp đồng thì phải nâng họ lên Quản lý, tức là cho luôn cả doanh thu, tài khoản và cài đặt.
  - Chủ nền tảng (`ROLE_PLATFORM_ADMIN`) đứng ngoài các studio, không đổi.
- **Sau thay đổi:**
  - **Quản lý** luôn có đủ mọi quyền, không tắt bớt được. Mỗi tài khoản còn lại có **một danh sách quyền riêng**, Quản lý bật/tắt từng quyền.
  - **Không thêm vai trò Leader.** "Leader" và "Nhân viên" là hai **mẫu quyền**: chọn mẫu thì các ô được đánh dấu sẵn, sau đó chỉnh từng ô cho từng người.
  - Trong tài liệu này, chỗ nào ghi "Leader được làm X" thì hiểu là: quyền X bật sẵn trong mẫu Leader.
  - **Danh sách quyền và mẫu mặc định:**

    | Nhóm | Quyền bật/tắt | Mẫu Leader | Mẫu Nhân viên | Chức năng |
    |---|---|:-:|:-:|---|
    | Dashboard | Xem doanh thu, biểu đồ | ☐ | ☐ | đã có |
    | Gói dịch vụ | Tạo | ☐ | ☐ | đã có |
    | | Sửa | ☐ | ☐ | đã có |
    | | Bật/tắt kinh doanh | ☐ | ☐ | đã có |
    | | Xóa | ☐ | ☐ | đã có |
    | Hợp đồng | Tạo | ☑ | ☐ | đã có |
    | | Sửa | ☑ | ☐ | CR-21 |
    | | Hủy | ☐ | ☐ | CR-21 |
    | | Xác nhận bàn giao, thu hồi link | ☑ | ☐ | đã có |
    | Thu chi | Xem sổ quỹ, tổng hợp | ☐ | ☐ | đã có |
    | | Ghi phiếu thu, chi | ☐ | ☐ | đã có |
    | | Ghi thu cho hợp đồng | ☑ | ☐ | CR-21 |
    | Lịch hẹn | Xem lịch toàn studio | ☑ | ☐ | đã có |
    | | Tạo | ☑ | ☑ | đã có |
    | | Duyệt, từ chối | ☑ | ☐ | duyệt đã có; từ chối làm ở CR này |
    | | Sửa, hủy, phân công lại | ☑ | ☐ | FN-ADM-CAL-03 (chưa làm) |
    | Kho | Thêm món, nhập file | ☑ | ☐ | thêm món đã có; nhập file CR-19 |
    | | Giữ lịch đồ | ☑ | ☑ | đã có |
    | | Duyệt giữ lịch đồ | ☑ | ☐ | CR-27 |
    | Nhân sự | Thêm hồ sơ | ☐ | ☐ | đã có |
    | | Giao và quản lý công việc | ☑ | ☐ | đã có |
    | Khách hàng | Tạo, chuyển giai đoạn | ☑ | ☑ | đã có |
    | Nhà cung cấp | Thêm, sửa | ☑ | ☐ | CR-17 |

    - Quyền của chức năng chưa có thì thêm vào danh sách **khi làm CR đó**, để không có ô bật lên mà không có tác dụng.
    - Mẫu Nhân viên giữ đúng những gì nhân viên làm được hiện nay. Những thứ mọi tài khoản đang xem được thì không cần ô: gói dịch vụ, kho, khách hàng, danh sách nhân sự, hợp đồng (xem, tải PDF, gửi Zalo), lịch và công việc của mình.
  - **Chỉ Quản lý có, không trao được:** quản lý tài khoản và phân quyền, sửa cài đặt studio, Zalo OA. Nếu trao được quyền phân quyền, người nhận có thể tự cấp cho mình mọi quyền còn lại.
  - **Giao diện:**
    - *Cài đặt → Tài khoản đăng nhập → Sửa*: chọn Quản lý, hoặc chọn mẫu rồi bật/tắt từng quyền theo nhóm.
    - Danh sách tài khoản hiện "Quản lý", "Leader", "Nhân viên", hoặc "Tùy chỉnh" nếu quyền khác cả hai mẫu.
    - Không có quyền thì không thấy menu và nút tương ứng. Không xem được doanh thu thì trang Tổng quan chỉ có lịch hôm nay, như nhân viên hiện nay.
  - **Kiểm quyền ở backend cho từng API**, không chỉ ẩn nút. Gọi thẳng API mà thiếu quyền → `403`. Đổi quyền có hiệu lực **ngay ở lần bấm tiếp theo**, không cần đăng nhập lại; menu cập nhật khi tải lại trang.
  - **Tài khoản hiện có:** Quản lý giữ nguyên. Nhân viên nhận đúng mẫu Nhân viên, nên không ai mất hay thêm quyền.
  - **Duyệt lịch hẹn:**
    - Lịch do người **không** có quyền duyệt tạo thì ở trạng thái **Chờ xác nhận**. Người có quyền duyệt tạo thì lịch được duyệt sẵn.
    - Người có quyền bấm **Duyệt** (→ Đã xác nhận) hoặc **Từ chối** (kèm lý do, → Đã hủy).
  - **Thông báo theo người nhận:**
    - **Hiện tại** thông báo là **một bảng tin chung cho cả studio**. Một người bấm "đã đọc" thì thành đã đọc với mọi người.
    - **Sau thay đổi:** thông báo có thể gửi riêng cho một người, dùng cột `recipientUserId` có sẵn (hiện chỉ app mobile dùng). Mỗi người thấy thông báo chung và thông báo gửi riêng cho mình.
    - Dùng cho: báo người có quyền duyệt khi có lịch chờ, báo người tạo khi lịch được duyệt hoặc bị từ chối (CR-26), báo người nhận khách (CR-25), báo người được giao việc.
- **Không làm ở CR này:** studio tự tạo mẫu quyền riêng ("Sale", "Kho"), và giới hạn theo team (hệ thống chưa có "team"). Chỉnh từng người đã đủ cho studio ít người. Làm sau nếu nhiều tài khoản cần cùng một bộ quyền tùy chỉnh.
- **Chia hai phần, làm được riêng:**
  1. **Quyền theo tài khoản** (M): bảng quyền mới, kiểm quyền ở các API đang có, màn bật/tắt, ẩn menu và nút, test cho từng quyền.
  2. **Từ chối lịch và thông báo theo người nhận** (S–M).
- **Rủi ro:** bật nhầm ô thì lộ doanh thu. Vì vậy hai mẫu đều tắt sẵn các quyền xem tiền của cả studio, và quyền mới thêm sau này mặc định tắt với tài khoản đã có.
- **Tình trạng:** Phần 1 đã làm (2026-12-17, đặc tả v1.2.3, §1.5). Mẫu Leader giữ như bảng trên, bốn ô hủy hợp đồng, xem sổ quỹ, ghi phiếu thu chi, thêm hồ sơ nhân sự **tắt sẵn** (chủ dự án chốt 19/12/2026: Quản lý bật cho từng Leader khi cần). Phần 2 đã làm (2026-12-17, đặc tả v1.2.4). Báo người nhận khách làm cùng CR-25. Thông báo chung vẫn dùng chung dấu "đã đọc" cho cả studio.
- **Quyết định:** `[x] Duyệt cả hai phần  [ ] Chỉ phần 1  [ ] Bỏ  [ ] Sửa` — Ghi chú: duyệt phần 1 rồi phần 2 trong ngày 17/12.

### CR-23. Tùy chỉnh quyền cho từng tài khoản *(đã gộp vào CR-22)*

Ngày 17/12 người gửi làm rõ rằng quyền theo từng người mới là điều cần, không phải số vai trò. Phần bật/tắt quyền theo tài khoản đã chuyển vào [CR-22](#cr-22-phân-quyền-linh-động-theo-từng-tài-khoản). Số CR-23 giữ lại để các chỗ dẫn chiếu không bị sai.

### CR-24. Gộp nhân sự và tài khoản đăng nhập

- **Góp ý gốc (15/12 #1):** link phần nhân sự với tài khoản nhân viên của công ty, hoặc cho hai phần này kết nối với nhau. Ảnh chụp kèm theo cho thấy:
  - Trang Nhân sự có hồ sơ "Bui a".
  - Trang Tài khoản đăng nhập có tài khoản "Nhân".
  - Hai thứ này rời nhau.
- **Hiện tại:**
  - Có **hai danh sách riêng**:
    - **Nhân sự** (menu Nhân sự): hồ sơ NV-xxx, chức vụ, SĐT, giao việc, phân công lịch.
    - **Tài khoản đăng nhập** (Cài đặt): email, mật khẩu, vai trò.
  - Hệ thống **đã cho gắn** một tài khoản với một hồ sơ nhân sự, nhưng gắn **không bắt buộc**. Ô gắn nằm khuất trong form tài khoản ("Hồ sơ nhân sự: — Không gắn —"), và trang Nhân sự không cho biết ai đã có tài khoản.
  - **Hệ quả:**
    - Tài khoản Nhân viên chưa gắn hồ sơ thì **lịch trống trơn** (một phần của lỗi CR-26).
    - Việc giao cho hồ sơ "Bui a" không đến được người đăng nhập.
- **Sau thay đổi:**
  - **Tạo nhân sự kèm tài khoản:**
    - Form "Thêm nhân sự" có ô **"Tạo tài khoản đăng nhập"** (email, vai trò Leader/Nhân viên).
    - Bật ô đó thì tạo cả hồ sơ lẫn tài khoản cùng lúc, và hiện mật khẩu tạm như hiện nay.
  - **Tài khoản Leader và Nhân viên bắt buộc gắn một hồ sơ nhân sự.** Tạo tài khoản mà chưa có hồ sơ thì hệ thống tự tạo hồ sơ từ tên và SĐT. Vì hồ sơ nhân sự bắt buộc có SĐT, form tài khoản **bắt nhập SĐT** khi vai trò là Leader hoặc Nhân viên. Tài khoản Quản lý không bắt buộc.
  - **Thẻ nhân sự** hiện email đăng nhập và vai trò, hoặc nhãn "Chưa có tài khoản" kèm nút "Cấp tài khoản".
  - **Danh sách tài khoản** hiện mã NV và chức vụ của hồ sơ đã gắn.
  - **Dữ liệu cũ:** liệt kê các tài khoản Nhân viên đang chưa gắn hồ sơ để Quản lý gắn tay, hiện thành banner nhắc trong Cài đặt. Không tự đoán ghép theo tên.
- **Độ lớn:** S (phần gắn đã có trong backend; chủ yếu là form, ràng buộc và hiển thị).
- **Tình trạng:** Đã làm (2026-12-17, đặc tả v1.2.2) cho vai trò Nhân viên. Phần Leader chờ CR-22.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-25. Pipeline khách gắn hợp đồng và người phụ trách

- **Góp ý gốc (15/12 #2):** pipeline lead chưa tối ưu. Chưa link được với hợp đồng, chưa link được với nhân viên, nên không biết ai đang tiếp khách nào.
- **Hiện tại:**
  - Thẻ khách trên Kanban chỉ có tên, SĐT, Zalo, nhu cầu và ngày tạo. Kéo thả để đổi giai đoạn.
  - Hợp đồng **có** gắn khách trong dữ liệu, và giai đoạn khách tự đổi khi hợp đồng nhận cọc hoặc hoàn thành. Nhưng thẻ khách **không hiện** hợp đồng, và không bấm từ khách sang hợp đồng được.
  - Khách **không có** người phụ trách. Không lưu ai tạo khách.
  - Hồ sơ khách và lịch sử liên hệ (FN-ADM-CRM-02) đã có trong đặc tả nhưng chưa làm.
- **Sau thay đổi:**
  - **Người phụ trách:**
    - Khách có thêm `assignee`, là một nhân sự.
    - Khi tạo khách, người phụ trách mặc định là người đang đăng nhập. Quản lý và Leader đổi được.
    - Thẻ Kanban hiện avatar và tên người phụ trách. Có bộ lọc **"Khách của tôi"** và lọc theo nhân viên.
    - Nhân viên thấy toàn bộ pipeline như hiện nay. *(PO chọn: hay chỉ thấy khách của mình?)*
  - **Hợp đồng trên thẻ:**
    - Thẻ hiện mã `HD-xxx`, trạng thái thanh toán ("Đã cọc 30%", "Còn nợ") và đếm ngược ngày cưới.
    - Bấm vào thì mở hồ sơ hợp đồng (CR-21).
  - **Hồ sơ khách** (FN-ADM-CRM-02, làm luôn ở CR này):
    - Bấm vào thẻ mở bảng chi tiết: thông tin, người phụ trách, các hợp đồng, các lịch hẹn, ghi chú liên hệ (gọi, Zalo, gặp), dòng thời gian.
    - Nút theo giai đoạn: "Tạo hợp đồng" (điền sẵn khách), "Đặt lịch".
  - **Giao khách cho team:** khi chuyển khách sang "Đang thực hiện", chọn Leader nhận. Leader nhận thông báo kèm địa điểm và yêu cầu của khách. Đây là đúng quy trình người gửi mô tả ở YC 10.
- **Độ lớn:** M.
- **Quyết định:** `[x] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú: chủ dự án chốt 18/12/2026: nhân viên thấy toàn bộ pipeline, có lọc "Khách của tôi". Làm xong 18/12/2026 (đặc tả v1.2.11, migration V27). Người phụ trách là một hồ sơ nhân sự; đổi người phụ trách là quyền mới "Giao khách" (có trong mẫu Leader). "Giao khách cho team" là ô "Người phụ trách" trong hồ sơ khách, dùng được ở mọi giai đoạn, không bật hộp chọn khi kéo thẻ sang "Đang thực hiện" (giai đoạn này thường tự đổi khi nhận cọc, không ai kéo). Thông báo cho người nhận có SĐT, nhu cầu và ngày cưới; khách chưa có trường địa điểm nên chưa gửi được. Dòng thời gian của khách không chép lại các sự kiện của hợp đồng (đã có ở lịch sử hợp đồng). Chưa làm xóa khách.

### CR-26. Lỗi: lịch nhân viên tạo không hiện trên lịch của họ

- **Góp ý gốc (15/12 #3):** lịch chưa đồng bộ giữa các tài khoản chung studio. Nhân viên tạo lịch thì Quản lý nhận được, nhưng sau khi duyệt, lịch không hiện trên lịch của nhân viên.
- **Hiện tại (đã tìm ra hai nguyên nhân trong code):**
  1. **Lịch của Nhân viên chỉ gồm lịch hẹn mà họ được phân công.** Người tạo lịch **không được ghi lại** và cũng không tự được phân công. Nhân viên tạo lịch nhưng không tự chọn mình trong ô "Nhân sự" thì sẽ không bao giờ thấy lại lịch đó. Việc duyệt không liên quan.
  2. **Tài khoản Nhân viên chưa gắn hồ sơ nhân sự thì thấy lịch trống**, dù được phân công đi nữa. Ảnh ở góp ý #1 cho thấy tài khoản "Nhân" có thể đang ở tình trạng này (xem CR-24).
  3. Thêm hai điểm liên quan:
     - Nhân viên được phân công vào lịch hẹn thì **tự chuyển được lịch đó sang "Đã xác nhận"**, tức là tự duyệt.
     - Thông báo "Lịch hẹn mới" vào bảng tin chung, nên cả nhân viên cũng thấy, không riêng Quản lý.
- **Sau thay đổi:**
  - Lịch hẹn lưu **người tạo** (`created_by`, migration mới).
  - **Lịch của Nhân viên** gồm lịch hẹn mình được phân công **và** lịch hẹn mình tạo. Lịch mình tạo mà chưa phân công mình thì hiện viền nét đứt, có nhãn "Do bạn tạo".
  - Khi Nhân viên tạo lịch, ô "Nhân sự" **chọn sẵn chính họ** (bỏ chọn được).
  - **Nhân viên không được chuyển lịch từ "Chờ xác nhận" sang "Đã xác nhận"** (`403`), kể cả lịch mình được phân công. Chỉ Quản lý duyệt, và sau CR-22 thì thêm Leader. Quy tắc này phải đi cùng dòng trên: nếu không, mọi lịch nhân viên tạo sẽ tự gán họ và họ tự duyệt được.
  - **Duyệt hoặc từ chối** gửi thông báo riêng cho người tạo và người được phân công. Phần gửi riêng làm trong CR-22; trước khi có CR-22 thì vẫn vào bảng tin chung.
  - Tài khoản chưa gắn hồ sơ: trang Lịch hiện thông báo "Tài khoản của bạn chưa gắn hồ sơ nhân sự, hãy báo Quản lý", thay vì để trống không giải thích. CR-24 xử lý tận gốc.
- **Độ lớn:** S.
- **Tình trạng:** Đã làm (2026-12-17, đặc tả v1.2.2). Duyệt hoặc từ chối gửi thông báo riêng từ CR-22 phần 2.
- **Quyết định:** `[ ] Duyệt  [ ] Bỏ  [ ] Sửa` — Ghi chú:

### CR-27. Lịch sử dụng sản phẩm (trang phục, thiết bị)

- **Góp ý gốc (15/12 #4):** cần lên lịch sử dụng của sản phẩm, link với hợp đồng hoặc khách hàng có sẵn, và thay đổi trạng thái sản phẩm tùy theo lịch.
- **Hiện tại:**
  - **Backend đã có phần lõi:**
    - Giữ lịch một món đồ cho một khoảng ngày, gắn được với **lịch hẹn**.
    - Tự cộng thêm số ngày giặt hấp và chặn giữ trùng (`409`).
    - **Trạng thái món đồ tự tính theo lịch:** đang trong ngày thuê → *Đang dùng*; trong ngày giặt hấp → *Bảo trì*; còn lại → *Sẵn sàng*.
  - **Chưa có giao diện** để giữ lịch, xem lịch từng món hay hủy giữ lịch (FN-ADM-ASSET-03 trong đặc tả, chưa làm).
  - Giữ lịch không gắn trực tiếp với **hợp đồng** hay **khách**, chỉ qua lịch hẹn.
  - Chưa có bước giao và nhận trả đồ (FN-ADM-ASSET-04).
  - Thiết bị (`CAMERA_EQUIPMENT`) dùng chung cơ chế với trang phục.
- **Sau thay đổi:**
  - **Giữ lịch đồ từ ba nơi:**
    - Trang Kho: bấm vào món → "Giữ lịch".
    - Chi tiết lịch hẹn: mục "Trang phục & thiết bị".
    - Hồ sơ hợp đồng (CR-21): tab Lịch trình.
  - **Chọn đồ:** chọn loại, size và khoảng ngày (mặc định là ngày buổi −1 đến +1). Danh sách hiện *Trống* hoặc *Bận đến dd/MM* kèm lý do. Món bận bị mờ.
  - **Gắn với:** một lịch hẹn, **hoặc** một hợp đồng, **hoặc** một khách hàng (thuê đồ lẻ, không có lịch chụp). Thêm `contract_id` và `lead_id` vào giữ lịch (migration mới).
  - **Lịch từng món:** trang Kho → món → tab "Lịch sử dụng" dạng timeline. Ngày thuê màu hồng, ngày giặt hấp màu vàng. Có tên khách hoặc mã hợp đồng, bấm vào thì mở ra.
  - **Duyệt (CR-22):**
    - Nhân viên giữ lịch thì ở trạng thái **Chờ duyệt**. Đồ vẫn được tạm giữ để người khác không lấy trùng.
    - Leader hoặc Quản lý duyệt hoặc từ chối. Từ chối thì đồ được nhả ra.
  - **Trạng thái tự đổi theo lịch** như hiện nay. Thêm bước **Giao đồ / Nhận trả** (FN-ADM-ASSET-04) để trạng thái khớp thực tế: trả trễ thì khóa thêm ngày, trả hỏng thì chuyển *Bảo trì*.
  - Hủy lịch hẹn hoặc hợp đồng thì các giữ lịch chưa giao của nó tự hủy.
- **Độ lớn:** M (giao diện ASSET-03, gắn hợp đồng/khách, trạng thái chờ duyệt). Thêm ASSET-04: +S.
- **Quyết định:** `[ ] Duyệt  [x] Duyệt cả giao/nhận trả (ASSET-04)  [ ] Bỏ` — Ghi chú: làm xong 18/12/2026 (đặc tả v1.2.9), gồm cả giao/nhận trả vì mục "Sau thay đổi" có nêu. Thêm nút đánh dấu hỏng/đã sửa (`PATCH /assets/{id}/status`), vì nếu không có thì món trả hỏng không bao giờ cho thuê lại được. Giữ đồ cho lịch hẹn làm từ thẻ lịch hẹn; trang Kho chọn hợp đồng hoặc khách. Tên khách thuê lẻ chưa bấm mở được, vì CRM chưa có trang chi tiết khách. Việc giao/nhận hôm nay hiện ở đầu trang Kho, chưa đưa ra trang Tổng quan của nhân viên.

### CR-28. Bảng thu chi hiển thị gọn trên điện thoại

- **Góp ý gốc (15/12 #5):** chỉnh lại tỉ lệ hiển thị của bảng doanh thu trong mục kế toán, khi mở bằng trình duyệt trên điện thoại. Ảnh chụp kèm theo là trang Thu chi trên iPhone (bản demo).
- **Hiện tại:**
  - Bảng "Giao dịch gần đây" có 4 cột: Ngày, Nội dung, Loại khoản, Số tiền. Mỗi ô có lề ngang rộng.
  - Trên màn hình khoảng 390 px:
    - Cột **Số tiền bị cắt** ("+5.0…"), tiêu đề "Số tiền" không thấy. Bảng phải kéo ngang mới xem hết, nhưng người dùng không biết là kéo được.
    - Cột **Nội dung bị bóp còn 1–2 chữ mỗi dòng** ("Thanh / toán / cọc / hợp / đồng…"), nên mỗi giao dịch cao gần nửa màn hình.
- **Sau thay đổi:**
  - **Màn hình nhỏ (< 640 px):** bảng chuyển thành **danh sách thẻ**, mỗi giao dịch một thẻ:

    ```
    Thanh toán cọc hợp đồng HD-002 - bui        +5.000.000đ
    14/12/2026 · TRX-004 · [Doanh thu HĐ]
    ```

    - Dòng 1: nội dung bên trái (tối đa 2 dòng, dài hơn thì "…"), số tiền bên phải. Số tiền luôn hiện đủ, màu xanh cho thu, đỏ cho chi.
    - Dòng 2: ngày, mã phiếu và nhãn loại khoản.
  - **Màn hình lớn:** giữ nguyên bảng như hiện nay.
  - Các thẻ tổng (Lợi nhuận tạm tính…) giữ nguyên, chỉ kiểm tra lại cỡ chữ để số tiền lớn không tràn.
  - Rà nhanh các bảng khác có cùng lỗi trên điện thoại (danh sách hợp đồng, kho) và ghi lại. Phần sửa các bảng đó chỉ làm nếu PO duyệt thêm.
- **Ảnh hưởng:** chỉ giao diện web, không đổi API hay dữ liệu.
- **Độ lớn:** S.
- **Tình trạng:** Đã làm (2026-12-17). Rà ở 390 px: bảng khách hàng/hợp đồng và bảng kho vẫn phải kéo ngang, chưa sửa (chờ PO).
- **Quyết định:** `[ ] Duyệt  [ ] Duyệt + sửa luôn các bảng khác  [ ] Bỏ` — Ghi chú:

---

## 3. Câu hỏi cho PO

Gom lại từ các CR ở trên để trả lời một lần:

1. **CR-22:** Mẫu Leader có nên bật sẵn: hủy hợp đồng, xem sổ quỹ, ghi phiếu thu chi chung, thêm nhân sự? → **Đã chốt 19/12/2026:** tắt sẵn; khi cần, Quản lý bật cho từng Leader.
2. **CR-25:** Nhân viên thấy toàn bộ pipeline, hay chỉ khách mình phụ trách? → **Đã chốt:** thấy toàn bộ.
3. **CR-16:** "File dự án mẫu" là file Excel master plan đã có, hay một file khác? → **Đã chốt:** file Excel master plan.
4. **CR-18:** Chọn cách (a) link Zalo hay (b) tài khoản khách? → **Đã chốt:** (a) link Zalo.
5. **CR-19:** Chỉ CSV, hay cần đọc thẳng .xlsx (phải thêm thư viện)? → **Đã chốt:** CSV và .xlsx, đồng ý thêm thư viện.
