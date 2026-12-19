# Web admin hoạt động thế nào

Tài liệu cho chủ sản phẩm, người hỗ trợ studio và đối tác. Mô tả web admin **đang làm được gì** (theo code và spec
v1.2.0), từ phía người cung cấp sản phẩm tới công việc hằng ngày trong một studio, và khi có nhiều studio cùng dùng.

Hướng dẫn cài đặt server: [docs/setup/deploy-linux.md](../setup/deploy-linux.md). Đặc tả chi tiết:
[docs/features/detailed_functional_specification.md](../features/detailed_functional_specification.md).

---

## 1. Ba vai trò

```
Quản trị nền tảng (người cung cấp sản phẩm)  →  màn /platform
 ├── Studio A ── Quản lý A ── Nhân viên A1, A2…   → dữ liệu riêng của A
 ├── Studio B ── Quản lý B ── Nhân viên B1…       → dữ liệu riêng của B
 └── …
Ngoài web admin:
 - Khách cưới mở link hợp đồng từ Zalo (/c/…), không cần đăng nhập: xem hợp đồng, đồng ý, các buổi đã xếp, đếm ngược ngày cưới và đã trả tới đợt nào
 - App mobile WedPlanner hiện gói dịch vụ của mọi studio đang hoạt động
```

| Vai trò | Là ai | Thấy gì |
|---|---|---|
| **Quản trị nền tảng** | Người bán/cho thuê web admin | Chỉ danh sách studio, hạn thuê bao, số quản lý. **Không** xem được dữ liệu bên trong studio |
| **Quản lý** (studio) | Chủ hoặc quản lý studio | Toàn bộ dữ liệu và cài đặt của studio mình |
| **Nhân viên** (studio) | Leader, thợ chụp, makeup, sale… | Những gì Quản lý bật cho từng người (mục 3.4); mặc định là phần việc hằng ngày, không thấy sổ thu chi và doanh thu |

---

## 2. Phía người cung cấp: Quản trị nền tảng

Đăng nhập xong chỉ có một màn **Quản trị nền tảng**.

| Việc | Cách làm | Kết quả |
|---|---|---|
| Bán cho studio mới | **Thêm studio**: tên, logo, hạn thuê bao (trống = không giới hạn), thông tin hợp đồng (tuỳ chọn) và **một hoặc nhiều quản lý** (email + họ tên, tối đa 10) | Tạo studio và tài khoản cho từng quản lý. Mật khẩu tạm của mỗi người hiện **một lần**, gửi riêng cho từng người. Nhân viên do quản lý studio tự thêm trong *Cài đặt → Tài khoản*. Sửa tên/logo: nút bút chì |
| Thêm quản lý | Nút biểu tượng người trên dòng studio | Thêm tài khoản quản lý (mật khẩu tạm). Dùng khi chủ studio quên mật khẩu và studio không còn quản lý nào khác |
| Gia hạn | **Gia hạn** → chọn ngày hết hạn mới | Studio dùng tiếp tới ngày đó |
| Hết hạn | Tự động khi qua ngày hết hạn | Badge "Hết hạn". Mọi người của studio bị chặn ngay, kể cả đang dùng dở |
| Tạm ngưng / Kích hoạt | Nút trên dòng studio | Chặn hoặc mở lại ngay, không phụ thuộc hạn |
| Đổi mật khẩu của mình | Biểu tượng chìa khoá | Quên mật khẩu: đặt lại trên server ([hướng dẫn](../setup/deploy-linux.md#đặt-lại-mật-khẩu-quản-trị-nền-tảng)) |

- Studio bị chặn **không mất dữ liệu**: gia hạn hoặc kích hoạt lại là dùng tiếp. Gói dịch vụ của studio bị ẩn khỏi app
  mobile trong thời gian đó.
- **Chưa có:** thu tiền thuê bao tự động (thu ngoài hệ thống, chỉ ghi ngày hết hạn), xoá studio, xem dữ liệu bên trong
  studio (cố ý, để dữ liệu khách của studio là riêng tư).

---

## 3. Bên trong một studio

### 3.1. Thiết lập lần đầu (quản lý studio)

1. Đăng nhập bằng mật khẩu tạm → **bắt buộc đổi mật khẩu** trước khi làm gì khác.
2. **Cài đặt → Thông tin studio**: tên, địa chỉ, mã số thuế, người đại diện, tài khoản ngân hàng. In lên hợp đồng và hiện
   trên app mobile.
3. **Gói dịch vụ**: tạo các gói (tên, loại, giá, nội dung). Chưa có gói đang bán thì chưa tạo được hợp đồng.
4. **Nhân sự**: thêm thợ chụp, makeup… (mã NV-001…).
5. **Cài đặt → Tài khoản**: tạo đăng nhập cho nhân viên, gắn với hồ sơ nhân sự. Mỗi người nhận mật khẩu tạm.
6. *(Tuỳ chọn)* **Cài đặt → Zalo OA**: kết nối Zalo Official Account riêng của studio để gửi hợp đồng qua Zalo
   ([hướng dẫn](../setup/zalo-oa-zns.md)).

### 3.2. Luồng một khách cưới

```
Khách hỏi → CRM: Mới hỏi → Đang tư vấn → Chờ cọc
          → Tạo hợp đồng (HD-001, có ngày cưới, một hay nhiều gói) ── có tiền cọc? ── có: "Mới cọc", khách sang "Đang thực hiện"
          │                                      └─ không: "Nháp"
          → Gửi hợp đồng: Gửi Zalo (link) / Xuất PDF / Nhắn Zalo thủ công
          → Khách mở link: xem, tải PDF, bấm "Tôi đã đọc và đồng ý" → studio nhận thông báo
          → Lịch hẹn: thử váy, chụp, cưới… phân nhân sự (trùng giờ bị chặn)
          → Thuê đồ: khoá váy/vest theo ngày + ngày giặt hấp
          → Buổi chụp bắt đầu → hợp đồng "Đang thực hiện"
          → Thu các đợt còn lại ở Kế toán (trừ dần công nợ)
          → Xác nhận bàn giao → đủ tiền: hợp đồng và khách "Đã hoàn thành"
```

### 3.3. Các màn hình

| Màn | Dùng để | Quy tắc quan trọng |
|---|---|---|
| **Tổng quan** | Doanh thu tháng, hợp đồng đang chạy, khách đang chờ, tỉ lệ cho thuê trang phục, biểu đồ 12 tháng, lịch hôm nay | Nhân viên chỉ thấy lịch hôm nay của mình |
| **Lịch trình** | Lịch ngày/tuần/tháng, tạo lịch hẹn, phân nhân sự; chấm tím là ngày cưới của hợp đồng; bấm mã HĐ để mở hợp đồng | Một nhân viên không có hai lịch cùng ngày cùng giờ. Người có quyền duyệt tạo thì lịch được duyệt sẵn; người khác tạo thì chờ **Duyệt** hoặc **Từ chối** (kèm lý do). Trạng thái: Chờ xác nhận → Đã xác nhận → Đang thực hiện → Hoàn thành (hoặc Đã hủy) |
| **Khách hàng (CRM)** | Kanban giai đoạn khách (thẻ có người phụ trách, mã hợp đồng, đã trả bao nhiêu), lọc "Khách của tôi" / chưa giao / theo nhân viên; bấm thẻ mở hồ sơ khách: sửa thông tin, giao khách, hợp đồng, lịch hẹn, ghi chú liên hệ và dòng thời gian, nút "Tạo hợp đồng", "Đặt lịch"; danh sách hợp đồng | Người tạo khách là người phụ trách; người có quyền giao khách đổi được, người nhận được báo. Chưa có hợp đồng thì không kéo khách sang "Đang thực hiện"/"Đã hoàn thành". Giai đoạn tự đổi theo hợp đồng. Hủy hết hợp đồng thì khách "Đã mất", xem lại bằng ô "Hiện khách đã mất" |
| **Hợp đồng** | Tạo (gợi ý cọc 30%), bấm vào hợp đồng để xem chi tiết, lịch trình các buổi (thêm buổi ngay tại đó), phiếu thu và lịch sử; sửa (kể cả đổi gói), ghi thu, hủy, xuất PDF, gửi Zalo, thu hồi link, bàn giao | Cọc ≤ tổng giá trị. Link Zalo hết hạn sau 30 ngày; gửi lại thì link cũ mất hiệu lực. Đổi sang tổng thấp hơn số đã trả, hoặc hủy có hoàn tiền: tự ghi phiếu chi. Hủy thì hủy luôn lịch chưa diễn ra và nhả đồ. Đã hoàn thành / đã hủy thì chỉ xem |
| **Kho & Thiết bị** | Váy, vest, máy móc. Bấm vào món: lịch sử dụng (hồng = ngày thuê, vàng = giặt hấp), giữ lịch, đánh dấu hỏng/đã sửa. Giữ đồ cho lịch hẹn (nút "Trang phục & thiết bị" trên thẻ lịch), cho hợp đồng (tab Lịch trình) hoặc cho khách thuê lẻ. Đầu trang: việc hôm nay (chờ duyệt, cần giao, khách trả, quá hạn trả). Nút "Nhập từ file": tải file mẫu, chọn file .csv hoặc .xlsx (file nhiều sheet: tự chọn các sheet đúng mẫu, tick/bỏ tick để đổi), xem trước từng dòng (mới / cập nhật / bỏ qua / lỗi) rồi nhập | Mỗi món có số ngày giặt hấp sau khi trả; ngày thuê trùng hoặc rơi vào ngày giặt hấp bị từ chối, món bận hiện mờ kèm "Bận đến". Người không có quyền duyệt giữ lịch thì chờ duyệt, nhưng món đã được giữ. Trả trễ thì khóa thêm ngày và báo cả studio nếu ảnh hưởng khách sau; trả hỏng thì món ngưng cho thuê tới khi bấm "Đã sửa xong". Hủy lịch hẹn hoặc hợp đồng thì nhả đồ chưa giao |
| **Gói dịch vụ** | Tạo gói, bật/tắt đang bán | Gói đang bán hiện trên app mobile |
| **Nhân sự** | Danh sách, số lịch trong tháng, giao việc | Chỉ quản lý |
| **Nhà cung cấp** | Danh bạ riêng của studio: địa điểm chụp, nhà hàng, đối tác chụp/quay, makeup, hoa… kèm người liên hệ, link, đánh giá nội bộ và bảng giá; lọc theo loại, tìm theo tên hoặc khu vực | Form lịch hẹn chọn địa điểm từ danh bạ để điền địa chỉ. Phiếu chi chọn được nhà cung cấp. Xóa nhà cung cấp thì phiếu chi cũ vẫn còn |
| **Kế toán** | Sổ thu chi (TRX-001…), tổng thu/chi/lãi tháng | Khoản thu gắn hợp đồng trừ công nợ; không thu quá số còn nợ; hợp đồng đã hoàn thành hoặc đã hủy không thu thêm |
| **Thông báo, tìm kiếm** | Chuông (hợp đồng mới, đã thu tiền, khách đồng ý…), Ctrl+K tìm khách/hợp đồng theo tên, số điện thoại, mã | Gửi riêng từng người: lịch chờ duyệt, lịch được duyệt hoặc bị từ chối, giữ đồ chờ duyệt / đã duyệt / bị hủy, việc được giao. Các thông báo còn lại là chung cho studio, một người đọc là cả studio đã đọc |

### 3.4. Quản lý và quyền của từng người

Quản lý làm được mọi việc. Với những người còn lại, Quản lý **bật/tắt từng quyền cho từng người** ở *Cài đặt → Tài khoản → Sửa*.
Chọn một mẫu để các ô được đánh dấu sẵn, rồi chỉnh thêm nếu cần:

| | Quản lý | Mẫu Leader | Mẫu Nhân viên |
|---|---|---|---|
| Tổng quan (số liệu tiền) | ✅ | Chỉ lịch hôm nay | Chỉ lịch hôm nay |
| Lịch trình | Tất cả | Tất cả, duyệt hoặc từ chối lịch | Tạo lịch; chỉ thấy và cập nhật lịch của mình |
| Khách hàng (CRM); xem, xuất, gửi Zalo hợp đồng | ✅ | ✅ | ✅ |
| Giao khách, đổi người phụ trách | ✅ | ✅ | — |
| Nhà cung cấp | ✅ | Xem, thêm, sửa, xóa | Xem |
| Tạo, sửa hợp đồng, ghi thu cho hợp đồng, bàn giao, thu hồi link | ✅ | ✅ | — |
| Hủy hợp đồng | ✅ | — | — |
| Kho | ✅ | Xem, giữ lịch, duyệt giữ lịch, giao/nhận trả, thêm đồ, đánh dấu hỏng | Xem, giữ lịch (chờ duyệt), giao/nhận trả |
| Nhân sự | ✅ | Giao việc | — |
| Gói dịch vụ, Kế toán | ✅ | — (bật được) | — (bật được) |
| Tài khoản và quyền, cài đặt studio, Zalo OA | ✅ | Không trao được | Không trao được |

- Người không có quyền thì không thấy menu và nút tương ứng. Đổi quyền có hiệu lực ngay; người đó tải lại trang để thấy menu mới.
- Quản lý tạo, khoá tài khoản và đặt lại mật khẩu cho người khác. Không tự khoá hay tự hạ quyền mình; studio luôn còn ít
  nhất một quản lý.
- Sai mật khẩu 5 lần → khoá 15 phút. Khoá tài khoản hoặc đổi quyền có hiệu lực **ngay**, không chờ đăng nhập lại.

---

## 4. Khi có nhiều studio

Tất cả dùng chung một web và một database, nhưng:

- **Dữ liệu tách hoàn toàn:** khách, hợp đồng, lịch, kho, nhân sự, sổ thu chi, thông báo, gói, cài đặt. Studio B không
  xem, sửa hay tìm thấy được gì của studio A (có test tự động kiểm tra).
- **Mã chứng từ riêng:** mỗi studio bắt đầu từ HD-001, NV-001, TRX-001.
- **Cài đặt riêng:** thông tin in hợp đồng, tài khoản ngân hàng, Zalo OA. Tin Zalo gửi từ OA của chính studio.
- **Email duy nhất toàn hệ thống:** một email chỉ thuộc một tài khoản. Một người làm cho hai studio cần hai email.
- **App mobile:** cô dâu chú rể thấy gói của **mọi** studio đang hoạt động, kèm tên, địa chỉ, Zalo của studio đó. Studio
  bị tạm ngưng hoặc hết hạn thì gói tự ẩn.
- **Với người cung cấp:** mỗi khách mới chỉ là một lần "Thêm studio", không cài thêm server.

Mọi màn hình và quy tắc ở mục 3 chạy y hệt trong từng studio; người dùng đăng nhập là thấy đúng studio của mình.

---

## 5. Chưa làm

| Issue | Nội dung |
|---|---|
| #49 | Nhật ký thao tác (ai sửa gì, lúc nào) |
| #50 | Mã VietQR trên trang hợp đồng cho khách quét chuyển khoản |
| #51 | Ghi "Đã gửi Zalo" vào lịch sử hợp đồng |
| #52 | Lịch thanh toán nhiều đợt thực tế trên PDF và trang khách (hiện in theo mẫu 30/50/20) |
| #53 | Thử thật gửi tin Zalo và luồng mật khẩu tạm |
| #56 | Đưa backend mobile lên cùng server |

Chuẩn bị để vận hành (tài khoản, lưu ảnh, tốc độ): [operations-readiness.md](operations-readiness.md).
