# Wedding Master Plan (bản chuyển từ Excel)

> Nguồn: `docs/templates/Bản_sao_của_WEDDING_MASTER_PLAN.xlsx`, mẫu kế hoạch đám cưới **dành cho cặp đôi** (tác giả ghi @Tiktok: cuoinhan.wedding).
> Dữ liệu trong file là dữ liệu mẫu. Tài liệu này chép lại cấu trúc và nội dung để đối chiếu với sản phẩm, không phải đặc tả.
> Đề xuất rút ra từ file: [`docs/features/change-requests/2026-12-wedding-master-plan.md`](../features/change-requests/2026-12-wedding-master-plan.md).

**Viết tắt trong file:** CD = cô dâu, CR = chú rể, CSVC = cơ sở vật chất (đồ cần chuẩn bị), KB = kịch bản.
Người phụ trách luôn là người trong gia đình hoặc người cặp đôi thuê: *CD, CR, Bố mẹ CD, Bố mẹ CR, Trợ lý, Wedding Planner, Tất cả*.

## Tổng quan file

| Sheet | Dùng để | Cách nhập |
|---|---|---|
| HDSD | Hướng dẫn sử dụng | — |
| Thiết lập | Ngày các sự kiện và các danh sách thả xuống dùng ở mọi sheet | Điền tay |
| 0. Tổng quan | Đếm ngược ngày cưới, số việc và % tiến độ, chi phí dự kiến/thực tế, số khách, mốc từng sự kiện | Tự động |
| 1.1 Kế hoạch tổng quan | Việc chính theo sự kiện, vẽ thanh Gantt theo tuần tới D-day | Điền + tự vẽ |
| 1.2 Kế hoạch chi tiết | 157 việc cụ thể: hạng mục, phụ trách, hạn, số ngày chuẩn bị, trạng thái | Điền, tick khi xong |
| 1.3 Danh mục CSVC | 93 món đồ cần có: ngày dùng, ngày cần có, người chuẩn bị, nhà cung cấp | Điền, tick khi xong |
| 2.1 Tổng quan Chi phí | Ngân sách và thực chi theo hạng mục và theo người chi, tiến độ thanh toán | Tự động |
| 2.2 Chi phí Chi tiết | Từng khoản chi: ngân sách, thực tế, nhà cung cấp, thanh toán tối đa 3 lần, ai trả từng lần | Điền |
| 3. Đơn vị cung cấp | Công nợ từng nhà cung cấp, đã nhận hàng chưa, liên hệ | Một phần tự động |
| 4. Quản lý khách mời | 234 khách: của ai, nhóm, thiệp online/offline, đã mời, phản hồi, điểm đón, bàn | Điền |
| 5.1 Timeline tổng | Lịch giờ từng sự kiện trong ngày | Điền |
| 5.2 Kịch bản tiệc cưới | Kịch bản hội trường theo phút: MC, điều phối, LED, đèn, nhạc | Điền |
| 6. Nhạc cưới | Danh sách bài hát | Điền |
| Dữ liệu Tổng quan, Dữ liệu Tài chính | Bảng trung gian cho biểu đồ (ẩn / không sửa) | Tự động |

## Thiết lập

| Danh sách | Giá trị mẫu |
|---|---|
| Ngày các sự kiện | Dạm ngõ 2025-10-06 · Ăn hỏi - nạp tài 2025-10-06 · First look + vows 2025-10-13 · Cưới nhà gái 2025-11-13 · Cưới nhà trai 2025-12-20 |
| Các sự kiện lớn | Hai gia đình thống nhất, Chụp ảnh cưới, Lễ dạm ngõ, Lễ ăn hỏi - nạp tài, First look + Lễ vows, Tiệc cưới nhà gái, Lễ vu quy, Đám vui - nhà trai, Tiệc cưới nhà trai |
| Hạng mục (dùng cho việc và chi phí) | Di chuyển, Dụng cụ, Kỹ thuật, Sính lễ, Thiệp mời, Trang phục, Trang trí, Media, Nhân sự, Trang điểm, Hội trường, Phát sinh khác, Đồ cưới, Thời gian, Ăn uống, Nội dung, Khách mời |
| Người phụ trách | Tất cả, CD, CR, Bố mẹ CD, Bố mẹ CR, Trợ lý, Wedding Planner |
| Tiệc mời khách | Tiệc cưới nhà trai, Tiệc cưới nhà gái, First look + Lễ vows |
| Nhóm khách | Bạn gần nhà, Bạn cấp 2, Bạn cấp 3, Bạn ĐH, Đồng nghiệp, Họ hàng, Bạn thân, CLB, Bạn bè, Bạn bè của gia đình CD/CR |
| Điểm đón khách | Hà Nội, Nhà trai, Nhà gái, Sài Gòn, Khác |

## 0. Tổng quan (bảng điều khiển)

Các ô tự tính:
- **Đếm ngược:** `ngày cưới − hôm nay` → "N NGÀY ĐẾN ĐÁM CƯỚI".
- **Số việc** (157) và **% tiến độ** = số việc đã tick / tổng việc ở sheet 1.2.
- **Chi phí dự kiến** (610,5 triệu) và **thực tế** (525,05 triệu).
- **Số khách** (234; đã mời 183 = 78%; sẽ đi 85).
- **Mốc ngày từng sự kiện**, lấy từ 1.1 và 1.2.
- **Biểu đồ:** tiến độ việc theo sự kiện, chi phí thực tế/dự kiến.

Tiến độ mẫu theo sự kiện (sheet ẩn *Dữ liệu Tổng quan*): Chụp ảnh cưới 2/11 việc, First look 2/22, các sự kiện khác 0.

## 1.1 Kế hoạch tổng quan

Đầu sheet: ngày cưới, **số ngày cần chuẩn bị** (90) → **ngày bắt đầu chuẩn bị** = ngày cưới − 90.
Hạn của nhiều việc là **công thức tính lùi từ ngày sự kiện** (ví dụ `=ngày ăn hỏi − 7`, `=ngày cưới − 90`), nên đổi ngày cưới thì cả kế hoạch dịch theo.
Bên phải là lưới tuần đánh `x` khi tuần nằm trong [bắt đầu, hoàn thành] (Gantt), cột cuối là D-day.

| Sự kiện | Công việc chính | Người thực hiện | Ngày bắt đầu | Ngày hoàn thành | Trạng thái |
|---|---|---|---|---|---|
| Hai gia đình thống nhất | Thống nhất các ngày quan trọng (dạm ngõ, ăn hỏi, rước dâu, tiệc cưới) | Bố mẹ CR, Bố mẹ CD | 2025-09-06 | 2025-09-21 |  |
| Chụp ảnh cưới | Chốt đơn vị chụp ảnh cưới<br>Chuẩn bị ý tưởng, concept<br>Chỉnh sửa và nghiệm thu,... | Bố mẹ CD, Bố mẹ CR | 2025-09-21 | 2025-10-22 |  |
| Lễ dạm ngõ | Đặt tráp dạm ngõ,... | Bố mẹ CR, CR | 2025-09-15 | 2025-09-29 |  |
| Lễ dạm ngõ | Dọn dẹp, trang trí tư gia<br>Chuẩn bị tiệc tiếp đón nhà trai,... | Bố mẹ CD, CD | 2025-09-15 | 2025-09-29 |  |
| Lễ ăn hỏi - nạp tài | Trang trí tư gia nhà gái<br>Thuê MC,... | Bố mẹ CD, CD | 2025-08-15 | 2025-09-29 |  |
| Lễ ăn hỏi - nạp tài | Chuẩn bị trang phục | Tất cả | 2025-08-15 | 2025-09-29 |  |
| Lễ ăn hỏi - nạp tài | Mời khách | Tất cả | 2025-09-08 | 2025-09-22 |  |
| Lễ ăn hỏi - nạp tài | Đặt tráp ăn hỏi, nạp tài<br>Thuê đội bê tráp,... | Bố mẹ CR, CR | 2025-09-08 | 2025-09-22 |  |
| Tiệc cưới nhà gái | Đặt hội trường, đặt tiệc | Bố mẹ CD, CD | 2025-07-23 | 2025-08-07 |  |
| Tiệc cưới nhà gái | Trang trí hội trường, Thuê MC, Văn nghệ,... | Bố mẹ CD, CD | 2025-10-07 | 2025-11-06 |  |
| Tiệc cưới nhà gái | Chuẩn bị trang phục | Tất cả | 2025-10-07 | 2025-11-06 |  |
| Tiệc cưới nhà gái | Mời khách | Tất cả | 2025-10-23 | 2025-10-30 |  |
| First look + Lễ vows | Chuẩn bị ý tưởng, kịch bản first-look | CR, CD | 2025-09-15 | 2025-09-29 |  |
| First look + Lễ vows | Chuẩn bị địa điểm, trang trí | CD, CR, Trợ lý | 2025-09-15 | 2025-09-29 |  |
| First look + Lễ vows | Chuẩn bị thiệp vow và nội dung | CR, CD | 2025-09-29 | 2025-10-06 |  |
| Lễ vu quy | Trang trí tư gia nhà gái<br>Thuê MC,... | Bố mẹ CD, CD | 2025-12-06 | 2025-12-13 |  |
| Lễ vu quy | Lên lịch trình và sắp xếp đoàn xin dâu - rước dâu | Bố mẹ CR, Bố mẹ CD | 2025-12-06 | 2025-12-13 |  |
| Tiệc cưới nhà trai | Đặt hội trường, đặt tiệc | Bố mẹ CR, CR | 2025-08-22 | 2025-09-21 |  |
| Tiệc cưới nhà trai | Trang trí hội trường, Thuê MC, Văn nghệ,... | Bố mẹ CR, CR | 2025-11-13 | 2025-12-13 |  |
| Tiệc cưới nhà trai | Mời khách | Tất cả | 2025-11-22 | 2025-12-06 |  |
| Tiệc cưới nhà trai | Chuẩn bị trang phục | Tất cả | 2025-10-07 | 2025-12-06 |  |

## 1.2 Kế hoạch chi tiết

157 việc. Cột *Số ngày còn lại* (= hạn − hôm nay) bị bỏ vì thay đổi theo ngày mở file.
Tick *Trạng thái* thì dòng mờ đi. Phân bố theo sự kiện: Tiệc cưới nhà trai 40, Tiệc cưới nhà gái 33, Lễ vu quy 24, Lễ ăn hỏi 22, First look 22, Chụp ảnh cưới 11, Đám vui nhà trai 3, Hai gia đình thống nhất 2.
Theo hạng mục: Nhân sự 21, Trang phục 18, Trang trí 15, Thiệp mời 15, Nội dung 11, Dụng cụ 11, Media 10, Hội trường 9, Khách mời 8, Di chuyển 8, Đồ cưới 7, Trang điểm 6, Ăn uống 6, Sính lễ 5, Thời gian 3, Phát sinh khác 2, Kỹ thuật 2.

Mẫu việc lặp lại ở mỗi sự kiện: *Khảo sát → Chốt đơn vị cung cấp → Đặt cọc/Trao đổi chi tiết → Thực hiện → Nghiệm thu*.

| Sự kiện | Hạng mục | Công việc | Phụ trách | Ngày cần hoàn thành | Ngày bắt đầu | Số ngày cần để chuẩn bị | Trạng thái | Ghi chú |
|---|---|---|---|---|---|---|---|---|
| Hai gia đình thống nhất | Thời gian | Thống nhất lịch trình thủ tục đám cưới | Bố mẹ CR, Bố mẹ CD | 2025-09-21 | 2025-09-07 | 14 |  | Cần chốt đầu tiên |
| Hai gia đình thống nhất | Thời gian | Chọn ngày dạm ngõ, nạp tài, ăn hỏi, cưới | Tất cả | 2025-09-28 | 2025-09-14 | 14 |  | Cần chốt đầu tiên |
| Chụp ảnh cưới | Media | Ý tưởng ảnh cưới | CD, CR, Trợ lý | 2025-10-05 | 2025-09-28 | 7 |  |  |
| Chụp ảnh cưới | Media | Khảo sát & chốt bên chụp ảnh cưới | CD, CR, Trợ lý | 2025-10-08 | 2025-10-01 | 7 |  | Cần ưu tiên chốt sớm |
| Chụp ảnh cưới | Media | Liên hệ đơn vị chụp & chốt concept chụp | Trợ lý | 2025-10-11 | 2025-10-04 | 7 |  | Cần ưu tiên chốt sớm |
| Chụp ảnh cưới | Trang phục | Khảo sát trang phục ảnh cưới | Trợ lý | 2025-10-14 | 2025-10-07 | 7 |  |  |
| Chụp ảnh cưới | Trang phục | Chốt trang phục ảnh cưới | CD, CR | 2025-10-16 | 2025-10-13 | 3 |  |  |
| Chụp ảnh cưới | Trang điểm | Chốt đơn vị makeup | CD, CR | 2025-10-16 | 2025-10-13 | 3 | ✓ |  |
| Chụp ảnh cưới | Dụng cụ | Chuẩn bị đồ cho ảnh cưới: Hoa cưới,.. | Trợ lý | 2025-10-19 | 2025-10-12 | 7 | ✓ |  |
| Chụp ảnh cưới | Dụng cụ | Lên list pose ảnh cưới cho ngày chụp | Trợ lý | 2025-10-19 | 2025-10-16 | 3 |  |  |
| Chụp ảnh cưới | Thời gian | Đi chụp ảnh cưới | CD, CR | 2025-10-22 | 2025-10-21 | 1 |  |  |
| Chụp ảnh cưới | Media | Chọn ảnh + hoàn thiện album với studio | CD, CR | 2025-10-25 | 2025-10-11 | 14 |  |  |
| Chụp ảnh cưới | Media | Nghiệm thu file mềm, slide & ảnh cứng | CD, CR | 2025-11-01 | 2025-10-28 | 4 |  |  |
| First look + Lễ vows | Hội trường | Khảo sát địa điểm lễ vows | CD, CR, Trợ lý | 2025-09-22 | 2025-09-15 | 7 |  | Cần ưu tiên chốt sớm |
| First look + Lễ vows | Hội trường | Đánh giá và chốt địa điểm lễ vows | CD, CR, Trợ lý | 2025-09-29 | 2025-09-22 | 7 | ✓ | Cần ưu tiên chốt sớm |
| First look + Lễ vows | Hội trường | Trao đổi và đặt cọc địa điểm | CD, CR | 2025-10-06 | 2025-09-29 | 7 | ✓ | Cần ưu tiên chốt sớm |
| First look + Lễ vows | Trang trí | Khảo sát & chốt đơn vị cung cấp | CD, CR, Trợ lý | 2025-09-22 | 2025-09-15 | 7 |  | Cần ưu tiên chốt sớm |
| First look + Lễ vows | Trang trí | Chốt concept | CD, CR, Trợ lý | 2025-09-29 | 2025-09-22 | 7 |  |  |
| First look + Lễ vows | Nội dung | Idea nội dung, flow, các hoạt động | CD, CR | 2025-09-29 | 2025-09-15 | 14 |  |  |
| First look + Lễ vows | Dụng cụ | Chuẩn bị thiệp Vows | CD, CR, Trợ lý | 2025-10-10 | 2025-10-06 | 4 |  |  |
| First look + Lễ vows | Nội dung | Chuẩn bị nội dung Vows | CD, CR | 2025-10-13 | 2025-10-06 | 7 |  |  |
| First look + Lễ vows | Nội dung | Chuẩn bị nhạc | CD, CR, Trợ lý | 2025-10-06 | 2025-09-29 | 7 |  |  |
| First look + Lễ vows | Dụng cụ | Phát sinh khác tùy kịch bản chương trình | Trợ lý | 2025-10-06 | 2025-09-29 | 7 |  |  |
| First look + Lễ vows | Khách mời | Chốt số lượng khách mời | Bố mẹ CD | 2025-09-18 | 2025-09-15 | 3 |  |  |
| First look + Lễ vows | Khách mời | Chốt chi tiết danh sách khách mời | Bố mẹ CD, CD, CR | 2025-09-22 | 2025-09-15 | 7 |  |  |
| First look + Lễ vows | Thiệp mời | Chốt mẫu thiệp | Bố mẹ CD, CD, CR | 2025-09-22 | 2025-09-15 | 7 |  |  |
| First look + Lễ vows | Thiệp mời | Chốt đơn vị cung cấp thiệp | Bố mẹ CD, CD, CR | 2025-09-22 | 2025-09-15 | 7 |  |  |
| First look + Lễ vows | Thiệp mời | Chuẩn bị thiệp | Bố mẹ CD, CD, CR | 2025-09-29 | 2025-09-22 | 7 |  |  |
| First look + Lễ vows | Thiệp mời | Chuẩn bị landing page thiệp mời | CD, CR | 2025-09-29 | 2025-09-22 | 7 |  |  |
| First look + Lễ vows | Thiệp mời | Liên hệ & gửi thiệp/lời mời | Tất cả | 2025-10-06 | 2025-09-29 | 7 |  |  |
| First look + Lễ vows | Trang phục | Khảo sát trang phục | CD, CR, Trợ lý | 2025-09-29 | 2025-09-22 | 7 |  | Cần ưu tiên chốt sớm |
| First look + Lễ vows | Trang phục | Chốt trang phục | CD, CR | 2025-10-02 | 2025-09-29 | 3 |  | Cần ưu tiên chốt sớm |
| First look + Lễ vows | Trang điểm | Khảo sát & chốt, liên hệ make up | CD, CR, Trợ lý | 2025-09-29 | 2025-09-22 | 7 |  |  |
| First look + Lễ vows | Media | Khảo sát & chốt, liên hệ đơn vị cung cấp phóng sự | CD, CR, Trợ lý | 2025-09-29 | 2025-09-22 | 7 |  |  |
| First look + Lễ vows | Đồ cưới | Khảo sát, chốt đơn vị cung cấp, chốt mẫu hoa cầm tay | CD, CR, Trợ lý | 2025-09-29 | 2025-09-22 | 7 |  |  |
| Lễ ăn hỏi - nạp tài | Trang trí | Chốt ý tưởng trang trí đám hỏi | CD, CR | 2025-09-16 | 2025-09-02 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Trang trí | Khảo sát & chốt đơn vị cung cấp | CD, CR, Trợ lý | 2025-09-23 | 2025-09-09 | 14 |  | Cần ưu tiên chốt sớm |
| Lễ ăn hỏi - nạp tài | Sính lễ | Chốt số lượng, chủng loại tráp lễ ăn hỏi | Bố mẹ CR, CR | 2025-09-26 | 2025-08-27 | 30 |  |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Trao đổi & chốt bên đặt tráp | Bố mẹ CR, CR | 2025-09-29 | 2025-09-15 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Phong bì đội bê tráp | CD, CR | 2025-10-06 | 2025-09-29 | 7 |  |  |
| Lễ ăn hỏi - nạp tài | Nhân sự | Liên hệ nhờ người đón tiếp khách | Bố mẹ CD | 2025-10-06 | 2025-09-22 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Nhân sự | Khảo sát & liên hệ đội bê tráp/ phù dâu/ phù rể | CD, Trợ lý | 2025-09-29 | 2025-09-15 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Nhân sự | Trao đổi phổ biến với đội bê tráp | CD, Trợ lý | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Nhân sự | Script MC | CD, CR | 2025-10-06 | 2025-09-06 | 30 |  |  |
| Lễ ăn hỏi - nạp tài | Nhân sự | Khảo sát & liên hệ chốt MC | CD, CR, Trợ lý | 2025-10-06 | 2025-09-22 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Nhân sự | Trao đổi với MC về script và kịch bản | CD, CR, Trợ lý | 2025-10-09 | 2025-09-25 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Khách mời | Liên hệ danh sách đi ăn hỏi | Bố mẹ CR | 2025-09-29 | 2025-09-15 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Di chuyển | Thuê xe cho nhà trai | Bố mẹ CR, Trợ lý | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Phát sinh khác | Đặt phòng khách sạn ăn hỏi | Bố mẹ CR, Trợ lý | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Trang phục | Khảo sát & chốt đơn vị cung cấp áo dài CD + người thân | Tất cả, Trợ lý | 2025-10-02 | 2025-09-18 | 14 |  | Cần ưu tiên chốt sớm |
| Lễ ăn hỏi - nạp tài | Trang phục | Chốt áo dài đám hỏi CD | CD | 2025-10-02 | 2025-09-18 | 14 |  | Cần ưu tiên chốt sớm |
| Lễ ăn hỏi - nạp tài | Trang phục | Trang phục đội bê tráp | CD, CR | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Trang phục | Chốt Áo dài mẹ dâu | Bố mẹ CD | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Trang phục | Chốt Áo dài mẹ rể | Bố mẹ CR | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Trang điểm | Khảo sát & chốt, liên hệ make up | CD, CR, Trợ lý | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Media | Khảo sát & chốt, liên hệ đơn vị cung cấp phóng sự | CD, CR, Trợ lý | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Lễ ăn hỏi - nạp tài | Đồ cưới | Khảo sát, chốt đơn vị cung cấp, chốt mẫu hoa cầm tay | CD, CR, Trợ lý | 2025-10-02 | 2025-09-18 | 14 |  |  |
| Tiệc cưới nhà gái | Hội trường | Khảo sát địa điểm tiệc cưới | Bố mẹ CD, Trợ lý | 2025-08-15 | 2025-08-01 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà gái | Hội trường | Đánh giá và chốt địa điểm tiệc cưới | Bố mẹ CD, CD, CR | 2025-08-29 | 2025-08-15 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà gái | Hội trường | Trao đổi và đặt cọc địa điểm | Bố mẹ CD | 2025-09-05 | 2025-08-29 | 7 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà gái | Trang trí | Chốt ý tưởng trang trí hội trường | CD, CR | 2025-09-29 | 2025-09-15 | 14 |  |  |
| Tiệc cưới nhà gái | Trang trí | Chốt đơn vị cung cấp | CD, CR, Trợ lý | 2025-10-13 | 2025-09-29 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà gái | Nội dung | Ý tưởng nội dung, lịch trình, các hoạt động ngày cưới | CD, CR | 2025-10-20 | 2025-10-06 | 14 |  |  |
| Tiệc cưới nhà gái | Nội dung | Chuẩn bị slide ảnh cưới & slide các phần | CD, CR, Trợ lý | 2025-11-03 | 2025-09-19 | 45 |  |  |
| Tiệc cưới nhà gái | Nội dung | Chuẩn bị nhạc | CD, CR, Trợ lý | 2025-11-03 | 2025-10-04 | 30 |  |  |
| Tiệc cưới nhà gái | Dụng cụ | Chuẩn bị hậu cần khác | Trợ lý | 2025-11-03 | 2025-10-04 | 30 |  |  |
| Tiệc cưới nhà gái | Nội dung | Xếp chỗ, kịch bản sự kiện | CD, CR | 2025-11-03 | 2025-10-20 | 14 |  |  |
| Tiệc cưới nhà gái | Kỹ thuật | Thống nhất KB, âm thanh, ánh sáng, chạy rehearsal | Trợ lý | 2025-11-03 | 2025-10-20 | 14 |  |  |
| Tiệc cưới nhà gái | Nhân sự | Sắp xếp nhân sự đón, tiếp khách, hỗ trợ | Bố mẹ CD, Trợ lý | 2025-10-20 | 2025-10-06 | 14 |  |  |
| Tiệc cưới nhà gái | Nhân sự | Script MC | CD, CR | 2025-11-03 | 2025-10-04 | 30 |  |  |
| Tiệc cưới nhà gái | Nhân sự | Khảo sát & liên hệ chốt MC | CD, CR, Trợ lý | 2025-10-27 | 2025-10-13 | 14 |  |  |
| Tiệc cưới nhà gái | Nhân sự | Trao đổi với MC về script và kịch bản | CD, CR, Trợ lý | 2025-10-30 | 2025-10-16 | 14 |  |  |
| Tiệc cưới nhà gái | Khách mời | Chốt số lượng khách mời | Bố mẹ CD | 2025-09-29 | 2025-09-15 | 14 |  |  |
| Tiệc cưới nhà gái | Khách mời | Chốt chi tiết danh sách khách mời | Bố mẹ CD, CD, CR | 2025-10-13 | 2025-09-29 | 14 |  |  |
| Tiệc cưới nhà gái | Thiệp mời | Chốt mẫu thiệp | Bố mẹ CD, CD, CR | 2025-10-06 | 2025-09-22 | 14 |  |  |
| Tiệc cưới nhà gái | Thiệp mời | Chốt đơn vị cung cấp thiệp | Bố mẹ CD, CD, CR | 2025-10-09 | 2025-09-25 | 14 |  |  |
| Tiệc cưới nhà gái | Thiệp mời | Chuẩn bị thiệp | Bố mẹ CD, CD, CR | 2025-10-16 | 2025-10-02 | 14 |  |  |
| Tiệc cưới nhà gái | Thiệp mời | Chuẩn bị landing page thiệp mời | CD, CR | 2025-10-16 | 2025-09-16 | 30 |  |  |
| Tiệc cưới nhà gái | Thiệp mời | Liên hệ & gửi thiệp/lời mời | Tất cả | 2025-10-30 | 2025-10-16 | 14 |  |  |
| Tiệc cưới nhà gái | Ăn uống | Tham khảo, lên danh sách món ăn | Bố mẹ CD, Trợ lý | 2025-10-30 | 2025-10-23 | 7 |  |  |
| Tiệc cưới nhà gái | Ăn uống | Ăn thử tiệc | Bố mẹ CD, Trợ lý | 2025-11-06 | 2025-10-30 | 7 |  |  |
| Tiệc cưới nhà gái | Ăn uống | Chốt Danh sách món, cách thức, thứ tự lên món | Bố mẹ CD, Trợ lý | 2025-11-06 | 2025-10-30 | 7 |  |  |
| Tiệc cưới nhà gái | Trang phục | Khảo sát các bên cung cấp váy cưới + vest | CD, CR, Trợ lý | 2025-10-14 | 2025-09-30 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà gái | Trang phục | Thử & chốt trang phục cưới + đi bàn | CD, CR | 2025-10-21 | 2025-10-07 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà gái | Trang phục | Khảo sát các bên cung cấp áo dài mẹ + vest bố | Bố mẹ CD, Bố mẹ CR, Trợ lý | 2025-10-24 | 2025-10-10 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà gái | Trang phục | Thử & chốt áo dài mẹ + vest cưới | Bố mẹ CD, Bố mẹ CR, Trợ lý | 2025-10-24 | 2025-10-10 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà gái | Trang điểm | Khảo sát & chốt, liên hệ make up | CD, Trợ lý | 2025-10-21 | 2025-10-07 | 14 |  |  |
| Tiệc cưới nhà gái | Media | Khảo sát & chốt, liên hệ đơn vị cung cấp phóng sự | CD, CR, Trợ lý | 2025-10-28 | 2025-10-14 | 14 |  |  |
| Tiệc cưới nhà gái | Đồ cưới | Khảo sát, chốt đơn vị cung cấp, chốt mẫu hoa/ quạt cầm tay | CD, CR, Trợ lý | 2025-10-28 | 2025-10-14 | 14 |  |  |
| Tiệc cưới nhà gái | Đồ cưới | Khảo sát, chốt đơn vị cung cấp, chốt nhẫn cưới | CD, CR | 2025-10-28 | 2025-10-14 | 14 |  |  |
| Lễ vu quy | Trang trí | Chốt concept trang trí | CD, CR | 2025-11-05 | 2025-10-29 | 7 |  |  |
| Lễ vu quy | Trang trí | Khảo sát & chốt đơn vị cung cấp | CD, CR, Trợ lý | 2025-11-12 | 2025-11-05 | 7 |  | Cần ưu tiên chốt sớm |
| Lễ vu quy | Sính lễ | Chốt số lượng, loại tráp lễ xin dâu | Bố mẹ CR, CR | 2025-11-19 | 2025-11-05 | 14 |  |  |
| Lễ vu quy | Sính lễ | Trao đổi & chốt bên đặt tráp | Bố mẹ CR, CR | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Nhân sự | Liên hệ người nhà đón tiếp khách nhà trai | Bố mẹ CD | 2025-11-19 | 2025-11-05 | 14 |  |  |
| Lễ vu quy | Di chuyển | Chốt số lượng và Danh sách đi đón dâu | Bố mẹ CR, CR | 2025-11-19 | 2025-11-12 | 7 |  |  |
| Lễ vu quy | Di chuyển | Liên hệ danh sách người đi đón dâu | Bố mẹ CR | 2025-11-19 | 2025-11-12 | 7 |  |  |
| Lễ vu quy | Di chuyển | Liên hệ đặt xe đoàn đón dâu | Bố mẹ CR, CR | 2025-11-26 | 2025-11-19 | 7 |  |  |
| Lễ vu quy | Phát sinh khác | Đặt phòng khách sạn đoàn đón dâu | Bố mẹ CR, Trợ lý | 2025-11-26 | 2025-11-19 | 7 |  |  |
| Lễ vu quy | Di chuyển | Liên hệ xe hoa | Bố mẹ CR, CR | 2025-11-26 | 2025-11-19 | 7 |  |  |
| Lễ vu quy | Trang trí | Trang trí xe hoa | Bố mẹ CR, CR | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Nhân sự | Liên hệ người lái xe hoa | Bố mẹ CR, CR | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Nhân sự | Sắp xếp nhân sự đón, tiếp khách, hỗ trợ | Bố mẹ CD, Trợ lý | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Nhân sự | Kịch bản MC | Bố mẹ CD, CD, CR | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Nhân sự | Khảo sát & liên hệ chốt MC | Bố mẹ CD, CD, CR, Trợ lý | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Nhân sự | Trao đổi với MC về lời dẫn và kịch bản | Bố mẹ CD, CD, CR, Trợ lý | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Khách mời | Nhà gái chốt danh sách đưa dâu | Bố mẹ CD | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Di chuyển | Liên hệ thuê xe đưa dâu nhà gái | Bố mẹ CR, Trợ lý | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Di chuyển | Sắp xếp người vào các xe đưa dâu | Bố mẹ CD | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Di chuyển | Thống nhất lịch trình, cung đường di chuyển | Bố mẹ CD, Bố mẹ CR, Trợ lý | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Trang phục | Thử & chốt trang phục lễ vu quy + rước dâu | CD, CR | 2025-11-26 | 2025-11-12 | 14 |  | Cần ưu tiên chốt sớm |
| Lễ vu quy | Trang điểm | Khảo sát & chốt, liên hệ make up | CD, Trợ lý | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Media | Khảo sát & chốt, liên hệ đơn vị cung cấp phóng sự | CD, CR, Trợ lý | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Lễ vu quy | Đồ cưới | Khảo sát, chốt đơn vị cung cấp, chốt mẫu hoa cầm tay | CD, CR, Trợ lý | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Đám vui - nhà trai | Trang trí | Chốt bên chuẩn bị rạp, bàn ghế, đồ ăn | Bố mẹ CR | 2025-11-20 | 2025-11-06 | 14 |  |  |
| Đám vui - nhà trai | Trang trí | Trao đổi chi tiết trang trí, đồ cần chuẩn bị | Bố mẹ CR, Trợ lý | 2025-12-04 | 2025-11-20 | 14 |  |  |
| Đám vui - nhà trai | Nhân sự | Liên hệ nhờ người đón tiếp khách | Bố mẹ CR | 2025-12-04 | 2025-11-20 | 14 |  |  |
| Tiệc cưới nhà trai | Hội trường | Khảo sát danh sách trung tâm tiệc cưới | Bố mẹ CR | 2025-09-21 | 2025-08-22 | 30 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà trai | Hội trường | Đánh giá và chốt địa điểm tiệc cưới | Bố mẹ CR, CD, CR | 2025-10-05 | 2025-09-28 | 7 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà trai | Hội trường | Trao đổi và đặt cọc địa điểm | Bố mẹ CR | 2025-10-12 | 2025-10-05 | 7 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà trai | Trang trí | Tìm hiểu ý tưởng trang trí hội trường | CD, CR | 2025-11-26 | 2025-11-12 | 14 |  |  |
| Tiệc cưới nhà trai | Trang trí | Chốt đơn vị cung cấp & liên lạc đơn vị cung cấp | CD, CR | 2025-12-10 | 2025-11-26 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà trai | Trang trí | Chốt ý trưởng trang trí với đơn vị cung cấp | CD, CR | 2025-12-24 | 2025-12-10 | 14 |  |  |
| Tiệc cưới nhà trai | Trang trí | Chốt bản vẽ trang trí tư gia + hội trường | CD, CR | 2025-12-13 | 2025-11-29 | 14 |  |  |
| Tiệc cưới nhà trai | Nội dung | Idea nội dung, lịch trình, các hoạt động ngày cưới | CD, CR | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Nội dung | Chuẩn bị slide ảnh cưới & slide các phần | CD, CR, Trợ lý | 2025-12-13 | 2025-10-29 | 45 |  |  |
| Tiệc cưới nhà trai | Nội dung | Chuẩn bị nhạc | CD, CR, Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Chuẩn bị hậu cần khác | Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Nội dung | Xếp chỗ, kịch bản sự kiện | CD, CR | 2025-12-13 | 2025-11-29 | 14 |  |  |
| Tiệc cưới nhà trai | Kỹ thuật | Thống nhất KB, âm thanh, ánh sáng, chạy rehearsal | Trợ lý | 2025-12-13 | 2025-11-29 | 14 |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Khung ảnh cưới ở sảnh tiệc cưới | Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Thùng phong bì sảnh tiệc cưới | Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Gương check in | Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Wishing box | Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Quà khách mời trò chơi | Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Nhân sự | Sắp xếp nhân sự đón, tiếp khách, hỗ trợ | Bố mẹ CR, Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Nhân sự | Kịch bản MC | CD, CR | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Nhân sự | Khảo sát & liên hệ chốt MC | CD, CR, Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Nhân sự | Trao đổi với MC về lời dẫn và kịch bản | CD, CR, Trợ lý | 2025-12-13 | 2025-11-13 | 30 |  |  |
| Tiệc cưới nhà trai | Khách mời | Chốt số lượng khách mời | Tất cả | 2025-09-21 | 2025-09-14 | 7 |  |  |
| Tiệc cưới nhà trai | Khách mời | Chốt chi tiết danh sách khách mời | Tất cả | 2025-11-20 | 2025-11-06 | 14 |  |  |
| Tiệc cưới nhà trai | Thiệp mời | Chốt mẫu thiệp | CD, CR | 2025-11-13 | 2025-10-30 | 14 |  |  |
| Tiệc cưới nhà trai | Thiệp mời | Chốt đơn vị cung cấp thiệp | CD, CR | 2025-11-20 | 2025-11-06 | 14 |  |  |
| Tiệc cưới nhà trai | Thiệp mời | Chuẩn bị thiệp | CD, CR | 2025-11-27 | 2025-10-28 | 30 |  |  |
| Tiệc cưới nhà trai | Thiệp mời | Chuẩn bị landing page thiệp mời | CD, CR | 2025-11-27 | 2025-10-28 | 30 |  |  |
| Tiệc cưới nhà trai | Thiệp mời | Liên hệ & gửi thiệp/lời mời | CD, CR | 2025-12-06 | 2025-11-22 | 14 |  |  |
| Tiệc cưới nhà trai | Ăn uống | Tham khảo, lên danh sách món ăn | Bố mẹ CR, Trợ lý | 2025-11-20 | 2025-11-13 | 7 |  |  |
| Tiệc cưới nhà trai | Ăn uống | Ăn thử tiệc | Bố mẹ CR, Trợ lý | 2025-12-06 | 2025-11-29 | 7 |  |  |
| Tiệc cưới nhà trai | Ăn uống | Chốt Danh sách món, cách thức, thứ tự lên món | Bố mẹ CR, Trợ lý | 2025-12-06 | 2025-11-29 | 7 |  |  |
| Tiệc cưới nhà trai | Trang phục | Khảo sát các bên cung cấp váy cưới + vest | CD, CR, Trợ lý | 2025-11-20 | 2025-11-06 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà trai | Trang phục | Thử & chốt trang phục cưới + đi bàn | CD, CR | 2025-11-20 | 2025-11-06 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà trai | Trang phục | Khảo sát các bên cung cấp áo dài mẹ + vest bố | Bố mẹ CD, Bố mẹ CR, Trợ lý | 2025-11-20 | 2025-11-06 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà trai | Trang phục | Thử & chốt áo dài mẹ + vest cưới | Bố mẹ CD, Bố mẹ CR, Trợ lý | 2025-11-20 | 2025-11-06 | 14 |  | Cần ưu tiên chốt sớm |
| Tiệc cưới nhà trai | Trang điểm | Khảo sát & chốt, liên hệ make up | CD, Trợ lý | 2025-11-20 | 2025-11-06 | 14 |  |  |
| Tiệc cưới nhà trai | Media | Khảo sát & chốt, liên hệ đơn vị cung cấp phóng sự | CD, CR, Trợ lý | 2025-11-20 | 2025-11-06 | 14 |  |  |
| Tiệc cưới nhà trai | Đồ cưới | Khảo sát, chốt đơn vị cung cấp, chốt mẫu hoa cầm tay | CD, CR, Trợ lý | 2025-11-20 | 2025-11-06 | 14 |  |  |
| Tiệc cưới nhà trai | Đồ cưới | Nhớ mang nhẫn cưới!!! | CR | 2025-12-20 | 2025-12-06 | 14 |  |  |

## 1.3 Danh mục CSVC (đồ cần chuẩn bị)

93 món, đã chuẩn bị 43 (46%). Tiến độ theo sự kiện: Chụp ảnh cưới 8/8, Lễ dạm ngõ 5/5, Lễ ăn hỏi 4/22, First look 4/12, Tiệc nhà gái 5/9, Lễ vu quy 10/12, Tiệc nhà trai 7/25.
*Ngày cần có* thường = *ngày sử dụng* − 7.

| Sự kiện | Hạng mục | CSVC | Ngày sử dụng | Ngày cần có | Người chuẩn bị | Đơn vị cung cấp | Hoàn thành | Ghi chú |
|---|---|---|---|---|---|---|---|---|
| Chụp ảnh cưới | Trang phục | Voan cô dâu | 2025-09-21 | 2025-09-14 | Trợ lý |  | ✓ |  |
| Chụp ảnh cưới | Đồ cưới | Hoa cầm tay | 2025-09-21 | 2025-09-14 | CD |  | ✓ |  |
| Chụp ảnh cưới | Dụng cụ | Giày thoải mái | 2025-09-21 | 2025-09-14 | Trợ lý |  | ✓ |  |
| Chụp ảnh cưới | Dụng cụ | Ô Nhật cô dâu | 2025-09-21 | 2025-09-14 | Trợ lý, CD |  | ✓ |  |
| Chụp ảnh cưới | Trang phục | Giày cưới cô dâu | 2025-09-21 | 2025-09-14 | Trợ lý |  | ✓ |  |
| Chụp ảnh cưới | Dụng cụ | Pháo tung | 2025-09-21 | 2025-09-14 | Trợ lý |  | ✓ |  |
| Chụp ảnh cưới | Trang phục | Váy chụp ảnh cưới cô dâu | 2025-09-21 | 2025-09-14 | CD, Trợ lý |  | ✓ |  |
| Chụp ảnh cưới | Trang phục | Vest chú rể | 2025-09-21 | 2025-09-14 | CR |  | ✓ |  |
| Lễ dạm ngõ | Sính lễ | Tráp dạm ngõ | 2025-10-06 | 2025-09-29 | CR |  | ✓ |  |
| Lễ dạm ngõ | Sính lễ | Hoa tặng cô dâu (optional) | 2025-10-06 | 2025-09-29 | CR |  | ✓ |  |
| Lễ dạm ngõ | Di chuyển | Xe di chuyển cho nhà trai | 2025-10-06 | 2025-09-29 | CR |  | ✓ |  |
| Lễ dạm ngõ | Trang trí | Trang trí tại nhà cô dâu | 2025-10-06 | 2025-09-29 | CD |  | ✓ |  |
| Lễ dạm ngõ | Ăn uống | Đặt cỗ mời nhà trai | 2025-10-06 | 2025-09-29 | CD |  | ✓ |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Tráp nạp tài- ăn hỏi | 2025-10-06 | 2025-09-29 | CR |  | ✓ |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Khay nạp tài | 2025-10-06 | 2025-09-29 | CR |  | ✓ |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Khay lại quả | 2025-10-06 | 2025-09-29 | CR |  | ✓ |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Đặt xe đội bê tráp | 2025-10-06 | 2025-09-29 | CR |  | ✓ |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Chỗ nghỉ đội bê tráp | 2025-10-06 | 2025-09-29 | CR |  |  |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Lì xì đội bê tráp | 2025-10-06 | 2025-09-29 | CR |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang phục | Áo dài cô dâu | 2025-10-06 | 2025-09-29 | CD |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang phục | Áo vest chú rể | 2025-10-06 | 2025-09-29 | CR |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang phục | Áo dài mẹ dâu | 2025-10-06 | 2025-09-29 | CD |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang phục | Áo dài mẹ rể | 2025-10-06 | 2025-09-29 | CD |  |  |  |
| Lễ ăn hỏi - nạp tài | Sính lễ | Trang phục đội bê tráp | 2025-10-06 | 2025-09-29 | CD |  |  |  |
| Lễ ăn hỏi - nạp tài | Dụng cụ | USB nhạc | 2025-10-06 | 2025-09-29 | Trợ lý |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang phục | Khung ảnh cưới | 2025-10-06 | 2025-09-29 | Trợ lý |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang trí | Phông chụp ảnh | 2025-10-06 | 2025-09-29 | Trợ lý, CD |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang trí | Cổng hoa | 2025-10-06 | 2025-09-29 | Trợ lý |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang trí | Bàn ghế tiếp khách & cốc ấm chén | 2025-10-06 | 2025-09-29 | Trợ lý |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang trí | Thảm trải | 2025-10-06 | 2025-09-29 | Trợ lý |  |  |  |
| Lễ ăn hỏi - nạp tài | Dụng cụ | Pháo bắn | 2025-10-06 | 2025-09-29 | Trợ lý |  |  |  |
| Lễ ăn hỏi - nạp tài | Di chuyển | Xe di chuyển cho nhà trai | 2025-10-06 | 2025-09-29 | Trợ lý |  |  |  |
| Lễ ăn hỏi - nạp tài | Di chuyển | Chỗ ở cho nhà trai | 2025-10-06 | 2025-09-29 | Trợ lý |  |  |  |
| Lễ ăn hỏi - nạp tài | Đồ cưới | Hoa cưới/ Quạt cầm tay | 2025-10-06 | 2025-09-29 | Trợ lý, CD |  |  |  |
| Lễ ăn hỏi - nạp tài | Trang trí | Bánh kẹo, hoa quả decor khay quả | 2025-10-06 | 2025-09-29 | Bố mẹ CD |  |  |  |
| First look + Lễ vows | Trang phục | Váy cưới cô dâu | 2025-10-13 | 2025-10-06 | CD, Trợ lý |  |  |  |
| First look + Lễ vows | Trang phục | Vest chú rể | 2025-10-13 | 2025-10-06 | CR |  |  |  |
| First look + Lễ vows | Thiệp mời | Thiệp mời giấy | 2025-10-13 | 2025-10-06 | Trợ lý |  |  |  |
| First look + Lễ vows | Thiệp mời | Thiệp mời online landing page | 2025-10-13 | 2025-10-06 | Trợ lý |  |  |  |
| First look + Lễ vows | Dụng cụ | Hoa cưới cầm tay | 2025-10-13 | 2025-10-06 | CD, Trợ lý |  | ✓ |  |
| First look + Lễ vows | Dụng cụ | Ảnh cưới | 2025-10-13 | 2025-10-06 | Trợ lý |  |  |  |
| First look + Lễ vows | Dụng cụ | USB nhạc | 2025-10-13 | 2025-10-06 | Trợ lý |  |  |  |
| First look + Lễ vows | Trang trí | Background trang trí sân khấu | 2025-10-13 | 2025-10-06 | CD, Trợ lý, CR |  | ✓ |  |
| First look + Lễ vows | Dụng cụ | Thiệp viết Vows | 2025-10-13 | 2025-10-06 | CD |  |  |  |
| First look + Lễ vows | Trang trí | Bàn ghế cho khách mời | 2025-10-13 | 2025-10-06 | Tất cả |  |  |  |
| First look + Lễ vows | Trang trí | Các đồ decor khác | 2025-10-13 | 2025-10-06 | Tất cả |  | ✓ |  |
| First look + Lễ vows | Ăn uống | Đồ uống/đồ ăn nhẹ cho khách mời | 2025-10-13 | 2025-10-06 | Trợ lý |  | ✓ |  |
| Tiệc cưới nhà gái | Thiệp mời | Thiệp mời giấy | 2025-11-13 | 2025-11-06 | Trợ lý |  |  |  |
| Tiệc cưới nhà gái | Thiệp mời | Thiệp mời online landing page | 2025-11-13 | 2025-11-06 | Trợ lý |  | ✓ |  |
| Tiệc cưới nhà gái | Đồ cưới | Hoa cưới | 2025-11-13 | 2025-11-06 | Trợ lý |  |  |  |
| Tiệc cưới nhà gái | Dụng cụ | Ảnh cưới | 2025-11-13 | 2025-11-06 | CD |  | ✓ |  |
| Tiệc cưới nhà gái | Trang phục | Váy cưới | 2025-11-13 | 2025-11-06 | CD |  |  |  |
| Tiệc cưới nhà gái | Kỹ thuật | Slide trình chiếu | 2025-11-13 | 2025-11-06 | Trợ lý |  | ✓ |  |
| Tiệc cưới nhà gái | Kỹ thuật | Nhạc đám cưới | 2025-11-13 | 2025-11-06 | CD |  |  |  |
| Tiệc cưới nhà gái | Kỹ thuật | Slide ảnh cưới | 2025-11-13 | 2025-11-06 | Trợ lý |  | ✓ |  |
| Tiệc cưới nhà gái | Kỹ thuật | USB nhạc | 2025-11-13 | 2025-11-06 | Trợ lý |  | ✓ |  |
| Lễ vu quy | Đồ cưới | Nhẫn cưới | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Lễ vu quy | Sính lễ | Xe dâu | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Lễ vu quy | Trang phục | Trang phục cô dâu, chú rể | 2025-12-20 | 2025-12-13 | CR, Tất cả |  | ✓ |  |
| Lễ vu quy | Sính lễ | Trang trí xe dâu | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Lễ vu quy | Sính lễ | Tráp lễ xin dâu | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Lễ vu quy | Di chuyển | Xe di chuyển nhà trai đến nhà gái xin dâu | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Lễ vu quy | Di chuyển | Xe di chuyển bạn bè đến nhà gái xin dâu | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Lễ vu quy | Di chuyển | Xe di chuyển nhà gái đến nhà trai | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Lễ vu quy | Trang trí | Phông chụp ảnh tại nhà gái | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Lễ vu quy | Trang trí | Cổng hoa nhà gái | 2025-12-20 | 2025-12-13 | Trợ lý |  | ✓ |  |
| Lễ vu quy | Trang trí | Bàn ghế tiếp khách & cốc ấm chén | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Lễ vu quy | Di chuyển | Phòng ở cho đội rước dâu (nếu cần) | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Tiệc cưới nhà trai | Trang phục | Áo vest chú rể | 2025-12-20 | 2025-12-13 | CR |  | ✓ |  |
| Tiệc cưới nhà trai | Trang phục | Váy cưới cô dâu | 2025-12-20 | 2025-12-13 | CD, Trợ lý |  | ✓ |  |
| Tiệc cưới nhà trai | Trang phục | Vest 2 bố | 2025-12-20 | 2025-12-13 | Bố mẹ CD, Bố mẹ CR |  | ✓ |  |
| Tiệc cưới nhà trai | Trang phục | Áo dài mẹ | 2025-12-20 | 2025-12-13 | Bố mẹ CD, Bố mẹ CR |  | ✓ |  |
| Tiệc cưới nhà trai | Trang phục | Voan cô dâu | 2025-12-20 | 2025-12-13 | CD |  | ✓ |  |
| Tiệc cưới nhà trai | Di chuyển | Di chuyển đội make-up | 2025-12-20 | 2025-12-13 | CD |  | ✓ |  |
| Tiệc cưới nhà trai | Di chuyển | Xe di chuyển nhà gái rước dâu về nhà trai | 2025-12-20 | 2025-12-13 | CD |  | ✓ |  |
| Tiệc cưới nhà trai | Kỹ thuật | USB nhạc | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Trang phục | Khung ảnh cưới | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Trang trí | Phông chụp ảnh tại nhà trai | 2025-12-20 | 2025-12-13 | Bố mẹ CR, CR, Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Trang trí | Cổng hoa nhà trai | 2025-12-20 | 2025-12-13 | Bố mẹ CR, CR, Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Trang trí | Bàn ghế tiếp khách & cốc ấm chén | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Trang trí | Thảm trải | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Pháo bắn | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Đồ cưới | Cặp nhẫn cưới | 2025-12-20 | 2025-12-13 | CR |  |  |  |
| Tiệc cưới nhà trai | Đồ cưới | Hoa cưới cầm tay | 2025-12-20 | 2025-12-13 | CD, Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Bình gạo & gạo (cây để tưới/ khăn để tie the not) | 2025-12-20 | 2025-12-13 | CD, CR |  |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Ảnh cưới | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Dụng cụ | Quà cho khách mời | 2025-12-20 | 2025-12-13 | CD, Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Kỹ thuật | Lời dẫn MC | 2025-12-20 | 2025-12-13 | CR, Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Kỹ thuật | Slide trình chiếu | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Kỹ thuật | Video chiếu đám cưới | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Kỹ thuật | Slide ảnh cưới | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Kỹ thuật | Nhạc đám cưới | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |
| Tiệc cưới nhà trai | Đồ cưới | Hoa rút cuối đám cưới (optional) | 2025-12-20 | 2025-12-13 | Trợ lý |  |  |  |

## 2.1 Tổng quan Chi phí

| Chỉ số | Giá trị mẫu |
|---|---|
| Ngân sách dự kiến | 610.500.000 |
| Chi phí đã phát sinh | 525.050.000 (86% ngân sách) |
| Đã thanh toán | 487.310.500 (93% chi phí) |
| Còn phải trả | 37.739.500 |

**Theo người chi** (ngân sách / thực chi): CD 66,5tr / 68,0tr · CR 151tr / 132,6tr · Bố mẹ CR 226tr / 196,2tr · Bố mẹ CD 167tr / 90,5tr.

**Theo hạng mục** (ngân sách / thực tế / đã thanh toán): Hội trường 340tr / 279tr / 247,1tr · Trang trí 114tr / 102,6tr / 98,8tr · Sính lễ 37tr / 33,3tr · Trang phục 29tr / 26,1tr · Media 27tr / 24,3tr · Đồ cưới 19tr / 17,1tr · Di chuyển 13tr / 11,7tr · Trang điểm 10tr / 12,3tr (vượt 23%) · Nhân sự 10tr / 9tr · Thiệp mời 6,5tr / 5,85tr · Phát sinh khác 5tr / 3,8tr.

## 2.2 Chi phí Chi tiết

Mỗi khoản có tối đa 3 lần thanh toán, mỗi lần ghi **ai trả** (4 cột cuối trong file, không chép ở đây). Tên nhà cung cấp trong mẫu là chữ cái A–N.

| Sự kiện | Hạng mục | Chi tiết | Người chi kế hoạch | Ngân sách | Thực tế | Chênh lệch | Đơn vị cung cấp | Thực chi lần 1 | Thực chi lần 2 | Thực chi lần 3 | Còn lại phải chi |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Chụp ảnh cưới | Trang phục | Váy cưới cô dâu | CD | 10.000.000 | 9.000.000 | 1.000.000 | C | 7.200.000 | 900.000 | 450.000 | 450.000 |
| Chụp ảnh cưới | Media | Phát sinh (Ăn uống, di chuyển, lì xì ekip) | CR | 2.000.000 | 1.800.000 | 200.000 | B | 1.440.000 | 180.000 | 180.000 | 0 |
| Chụp ảnh cưới | Media | Gói chụp ảnh cưới pre-wedding | CR | 12.000.000 | 10.800.000 | 1.200.000 | A | 8.640.000 | 1.080.000 | 1.080.000 | 0 |
| Chụp ảnh cưới | Trang phục | Giày cô dâu | CR | 1.000.000 | 900.000 | 100.000 | D | 720.000 | 90.000 | 90.000 | 0 |
| Chụp ảnh cưới | Trang phục | Áo dài cô dâu | CR | 2.000.000 | 1.800.000 | 200.000 | E | 1.440.000 | 180.000 | 90.000 | 90.000 |
| Chụp ảnh cưới | Trang phục | Áo dài chú rể | CR | 2.000.000 | 1.800.000 | 200.000 | F | 1.440.000 | 180.000 | 180.000 | 0 |
| Chụp ảnh cưới | Trang phục | Vest chú rể | CR | 3.000.000 | 2.700.000 | 300.000 | G | 2.160.000 | 270.000 | 270.000 | 0 |
| Chụp ảnh cưới | Trang phục | Giày chú rể | CR | 2.000.000 | 1.800.000 | 200.000 | H | 1.440.000 | 180.000 | 180.000 | 0 |
| Tất cả | Nhân sự | Trợ lí đám cưới | CR | 10.000.000 | 9.000.000 | 1.000.000 | C | 7.200.000 | 900.000 |  | 900.000 |
| Lễ ăn hỏi - nạp tài | Media | Chụp ảnh phóng sự ngày dạm ngõ, ăn hỏi | CD | 5.000.000 | 4.500.000 | 500.000 | D | 3.600.000 | 450.000 | 450.000 | 0 |
| Lễ ăn hỏi - nạp tài | Trang điểm | Make-up cô dâu, người nhà | CD | 3.000.000 | 2.700.000 | 300.000 | E | 2.160.000 | 270.000 | 270.000 | 0 |
| Lễ ăn hỏi - nạp tài | Sính lễ | Tráp dạm ngõ | Bố mẹ CR | 2.000.000 | 1.800.000 | 200.000 | F | 1.440.000 | 180.000 | 180.000 | 0 |
| Lễ ăn hỏi - nạp tài | Sính lễ | Tráp ăn hỏi - nạp tài | Bố mẹ CR | 10.000.000 | 9.000.000 | 1.000.000 | A | 7.200.000 | 900.000 | 900.000 | 0 |
| Lễ ăn hỏi - nạp tài | Sính lễ | Tiền nạp tài | Bố mẹ CR | 20.000.000 | 18.000.000 | 2.000.000 | B | 14.400.000 | 1.800.000 | 1.800.000 | 0 |
| Lễ ăn hỏi - nạp tài | Sính lễ | Lì xì đội bê tráp | CR | 5.000.000 | 4.500.000 | 500.000 | C | 3.600.000 | 450.000 | 225.000 | 225.000 |
| Lễ ăn hỏi - nạp tài | Di chuyển | Thuê xe đoàn nhà trai đi ăn hỏi | Bố mẹ CR | 3.000.000 | 2.700.000 | 300.000 | D | 2.160.000 | 270.000 | 270.000 | 0 |
| Lễ ăn hỏi - nạp tài | Trang phục | Trang phục + Di chuyển đội bê tráp | CR | 3.000.000 | 2.700.000 | 300.000 | E | 2.160.000 | 270.000 | 270.000 | 0 |
| Lễ ăn hỏi - nạp tài | Trang phục | Trang phục cô dâu | CR | 3.000.000 | 2.700.000 | 300.000 | E | 2.160.000 | 270.000 | 270.000 | 0 |
| Lễ ăn hỏi - nạp tài | Trang phục | Trang phục chú rể | CR | 3.000.000 | 2.700.000 | 300.000 | E | 2.160.000 | 270.000 | 270.000 | 0 |
| Lễ ăn hỏi - nạp tài | Trang trí | Trang trí tư gia cô dâu (Cổng hoa, phông backdrop, hoa tươi trang trí bàn ghế) | CR | 12.000.000 | 10.800.000 | 1.200.000 | F | 8.640.000 | 1.080.000 | 1.080.000 | 0 |
| Lễ ăn hỏi - nạp tài | Trang trí | Rạp đám vui ăn hỏi tư gia cô dâu | Bố mẹ CD | 12.000.000 | 10.800.000 | 1.200.000 | A | 8.640.000 | 1.080.000 |  | 1.080.000 |
| Tiệc cưới nhà gái | Di chuyển | Khảo sát địa điểm tiệc cưới (Taxi) | CR | 1.000.000 | 900.000 | 100.000 | L | 720.000 | 90.000 | 45.000 | 45.000 |
| Tiệc cưới nhà gái | Thiệp mời | Thiệp cưới online | CD | 500.000 | 450.000 | 50.000 | M | 360.000 | 45.000 | 22.500 | 22.500 |
| Tiệc cưới nhà gái | Thiệp mời | Thiệp cưới tiệc nhà gái | CD | 3.000.000 | 2.700.000 | 300.000 | N | 2.160.000 | 270.000 | 135.000 | 135.000 |
| Tiệc cưới nhà gái | Media | Chụp ảnh phóng sự cưới | CD | 3.000.000 | 2.700.000 | 300.000 | C | 2.160.000 | 270.000 | 135.000 | 135.000 |
| Tiệc cưới nhà gái | Đồ cưới | Hoa cưới | CR | 1.000.000 | 900.000 | 100.000 | B | 720.000 | 90.000 | 45.000 | 45.000 |
| Tiệc cưới nhà gái | Phát sinh khác | Pháo giấy, USB phát nhạc,.. | CR | 1.000.000 | 900.000 | 100.000 | C | 720.000 | 90.000 | 90.000 | 0 |
| Tiệc cưới nhà gái | Trang điểm | Make-up cô dâu, người nhà | CR | 3.000.000 | 6.000.000 | -3.000.000 | D | 4.800.000 | 600.000 | 600.000 | 0 |
| Tiệc cưới nhà gái | Hội trường | Đặt tiệc nhà gái | Bố mẹ CD | 150.000.000 | 100.000.000 | 50.000.000 | E | 20.000.000 | 50.000.000 | 16.038.000 | 13.962.000 |
| Tiệc cưới nhà gái | Hội trường | MC, Văn nghệ, hoạt động khác | Bố mẹ CD | 5.000.000 | 4.500.000 | 500.000 | F | 3.600.000 | 450.000 | 450.000 | 0 |
| Tiệc cưới nhà gái | Trang trí | Trang trí sảnh (Phông chụp ảnh, bàn gallery) | CD | 15.000.000 | 13.500.000 | 1.500.000 | A | 10.800.000 | 1.350.000 | 1.350.000 | 0 |
| Tiệc cưới nhà gái | Trang trí | Trang trí hội trường (lối đi, sân khấu) | CD | 15.000.000 | 13.500.000 | 1.500.000 | A | 10.800.000 | 1.350.000 | 1.350.000 | 0 |
| Tiệc cưới nhà trai | Thiệp mời | Thiệp cưới tiệc nhà trai | CR | 3.000.000 | 2.700.000 | 300.000 | N | 2.160.000 | 270.000 | 270.000 | 0 |
| Tiệc cưới nhà trai | Media | Chụp ảnh phóng sự cưới | CD | 5.000.000 | 4.500.000 | 500.000 | D | 3.600.000 | 450.000 | 450.000 | 0 |
| Tiệc cưới nhà trai | Di chuyển | Thuê xe đoàn xin dâu nhà trai đến nhà gái | Bố mẹ CR | 3.000.000 | 2.700.000 | 300.000 | E | 2.160.000 | 270.000 | 270.000 | 0 |
| Tiệc cưới nhà trai | Di chuyển | Thuê xe tham dự đón dâu cho bạn bè | CD | 3.000.000 | 2.700.000 | 300.000 | F | 2.160.000 | 270.000 | 270.000 | 0 |
| Tiệc cưới nhà trai | Di chuyển | Thuê xe đưa dâu đoàn nhà gái | Bố mẹ CR | 3.000.000 | 2.700.000 | 300.000 | A | 2.160.000 | 270.000 | 270.000 | 0 |
| Tiệc cưới nhà trai | Trang trí | Tư gia nhà gái - Rạp + cổng hoa + backdrop | CR | 15.000.000 | 13.500.000 | 1.500.000 | A | 10.800.000 | 1.350.000 | 1.350.000 | 0 |
| Tiệc cưới nhà trai | Trang trí | Tư gia nhà trai - Rạp đám vui + cổng hoa + backdrop + phòng khách + phòng tân hôn | CR | 15.000.000 | 13.500.000 | 1.500.000 | C | 10.800.000 | 1.350.000 | 1.350.000 | 0 |
| Tiệc cưới nhà trai | Trang trí | Trung tâm tiệc cưới - Phông chụp ảnh + Sảnh | CR | 15.000.000 | 13.500.000 | 1.500.000 | D | 10.800.000 | 1.350.000 |  | 1.350.000 |
| Tiệc cưới nhà trai | Trang trí | Trung tâm tiệc cưới - Hội trường | CR | 15.000.000 | 13.500.000 | 1.500.000 | E | 10.800.000 | 1.350.000 |  | 1.350.000 |
| Tiệc cưới nhà trai | Trang điểm | Makeup cô dâu và người nhà cô dâu | CR | 3.000.000 | 2.700.000 | 300.000 | F | 2.160.000 | 270.000 | 270.000 | 0 |
| Tiệc cưới nhà trai | Trang điểm | Makeup chú rể và người nhà chú rể | CR | 1.000.000 | 900.000 | 100.000 | A | 720.000 | 90.000 | 90.000 | 0 |
| Tiệc cưới nhà trai | Hội trường | Đặt tiệc hội trường nhà trai | Bố mẹ CR | 180.000.000 | 170.000.000 | 10.000.000 | A | 130.000.000 | 22.050.000 |  | 17.950.000 |
| Tiệc cưới nhà trai | Hội trường | MC + Văn nghệ | Bố mẹ CR | 5.000.000 | 4.500.000 | 500.000 | C | 3.600.000 | 450.000 | 450.000 | 0 |
| Tiệc cưới nhà trai | Đồ cưới | Nhẫn cưới | CR | 15.000.000 | 13.500.000 | 1.500.000 | K | 10.800.000 | 1.350.000 | 1.350.000 | 0 |
| Tiệc cưới nhà trai | Đồ cưới | Hoa cưới | CD | 1.000.000 | 900.000 | 100.000 | D | 720.000 | 90.000 | 90.000 | 0 |
| Tiệc cưới nhà trai | Đồ cưới | Hoa rút/tung, bình gạo | CD | 2.000.000 | 1.800.000 | 200.000 | E | 1.440.000 | 180.000 | 180.000 | 0 |
| Tiệc cưới nhà trai | Phát sinh khác | Pháo giấy, USB,... | CD | 1.000.000 | 900.000 | 100.000 | F | 720.000 | 90.000 | 90.000 | 0 |
| Tiệc cưới nhà trai | Phát sinh khác | Tiệc cảm ơn bạn bè sau đám cưới | CR | 3.000.000 | 2.000.000 | 1.000.000 | F | 1.600.000 | 200.000 | 200.000 | 0 |

## 3. Đơn vị cung cấp

Tổng chi phí và đã thanh toán **cộng tự động** từ 2.2 theo tên nhà cung cấp. Người dùng điền: đã nhận hàng, ngày nhận, địa chỉ, liên hệ.

| Tên đơn vị cung cấp | Hạng mục | Chi tiết | Tổng chi phí | Đã thanh toán | Còn lại phải trả | Đã thanh toán xong | Đã nhận hàng | Ngày nhận hàng | Địa chỉ | Liên hệ | Ghi chú |
|---|---|---|---|---|---|---|---|---|---|---|---|
| C | Trang phục | Váy cưới cô dâu | 44.100.000 | 42.390.000 | 1.710.000 |  |  | 2026-12-19 |  |  |  |
| B | Media | Phát sinh (Ăn uống, di chuyển, lì xì ekip) | 20.700.000 | 20.655.000 | 45.000 |  |  | 2026-12-19 |  |  |  |
| A | Media | Gói chụp ảnh cưới pre-wedding | 244.700.000 | 225.670.000 | 19.030.000 |  |  | 2026-12-19 |  |  |  |
| D | Trang phục | Giày cô dâu | 33.000.000 | 31.650.000 | 1.350.000 |  |  | 2026-12-19 |  |  |  |
| E | Trang phục | Áo dài cô dâu | 130.600.000 | 115.198.000 | 15.402.000 |  |  | 2026-12-19 |  |  |  |
| F | Trang phục | Áo dài chú rể | 27.200.000 | 27.200.000 |  | ✓ | ✓ | 2026-12-19 |  |  |  |
| G | Trang phục | Vest chú rể | 2.700.000 | 2.700.000 |  | ✓ | ✓ | 2026-12-19 |  |  |  |
| H | Trang phục | Giày chú rể | 1.800.000 | 1.800.000 |  | ✓ |  | 2026-12-19 |  |  |  |
| L | Di chuyển | Khảo sát địa điểm tiệc cưới (Taxi) | 900.000 | 855.000 | 45.000 |  | ✓ | 2026-12-19 |  |  |  |
| M | Thiệp mời | Thiệp cưới online | 450.000 | 427.500 | 22.500 |  | ✓ | 2026-12-19 |  |  |  |
| N | Thiệp mời | Thiệp cưới tiệc nhà gái | 5.400.000 | 5.265.000 | 135.000 |  |  | 2026-12-19 |  |  |  |
| K | Đồ cưới | Nhẫn cưới | 13.500.000 | 13.500.000 |  | ✓ |  | 2026-12-19 |  |  |  |

## 4. Quản lý khách mời

Thống kê theo tiệc: Tiệc nhà trai 196 khách (đã mời 153, sẽ đi 61, xem xét 8, từ chối 52, chưa phản hồi 71) · Tiệc nhà gái 36 (đã mời 30, sẽ đi 22) · First look 2.
Ngoài ra đếm thiệp online/offline và số khách theo điểm đón.
Trạng thái: *Sẽ đi / Xem xét / Từ chối / (trống = chưa phản hồi)*. Mẫu không có tên khách. 5 dòng đầu:

| STT | Sự kiện | Khách của | Nhóm khách | Tên khách | Thiệp Onl/Offline | Đã mời | Trạng thái | Điểm đón | Xếp bàn | Ghi chú |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Tiệc cưới nhà gái | CD | Bạn gần nhà |  | Offline |  | Sẽ đi | Nhà trai | 1 |  |
| 2 | Tiệc cưới nhà gái | CD | Bạn gần nhà |  | Online |  | Xem xét | Nhà trai | 2 |  |
| 3 | Tiệc cưới nhà gái | CD | Bạn gần nhà |  | Online | ✓ | Từ chối | Nhà trai | 3 |  |
| 4 | Tiệc cưới nhà gái | CD | Bạn gần nhà |  | Online |  | Từ chối | Nhà trai | 4 |  |
| 5 | Tiệc cưới nhà gái | CD | Bạn gần nhà |  | Offline |  | Từ chối | Nhà trai | 5 |  |

## 5.1 Timeline tổng (lịch giờ trong ngày)

| Ngày | Sự kiện | Hoạt động | Bắt đầu | Kết thúc | Thời gian (giờ) | Ghi chú |
|---|---|---|---|---|---|---|
|  | Lễ Dạm Ngõ | Nhà trai đi từ nhà trai - nhà gái | 05:00 | 09:00 | 04:00 |  |
|  |  | Nhà trai có mặt tại nhà gái | 09:00 | 09:15 | 00:15 |  |
|  |  | Lễ dạm ngõ | 09:15 | 09:55 | 00:40 |  |
|  | Lễ Ăn hỏi - Nạp tài | Nhà trai đi từ nhà trai - nhà gái | 05:00 | 09:00 | 04:00 |  |
|  |  | Nhà trai có mặt tại nhà gái | 09:00 | 09:15 | 00:15 |  |
|  |  | Lễ ăn hỏi- nạp tài | 09:15 | 09:45 | 00:30 |  |
|  |  | Di chuyển ra KS tiệc cưới | 09:45 | 10:00 | 00:15 |  |
|  | Tiệc cưới nhà gái | Đón khách & Chụp ảnh | 10:00 | 10:30 | 00:30 |  |
|  |  | Lễ | 10:30 | 11:00 | 00:30 |  |
|  |  | Tiệc | 11:00 | 12:30 | 01:30 |  |
|  | Lễ Vu Quy | Nhà trai di chuyển đến nhà cô dâu | 06:00 | 06:15 | 00:15 |  |
|  |  | Làm lễ vu quy, đón dâu | 06:15 | 06:45 | 00:30 |  |
|  |  | Nhà trai đón dâu từ nhà gái - nhà trai | 06:45 | 09:55 | 03:10 |  |
|  |  | Cô dâu nhập gia | 09:55 | 10:25 | 00:30 |  |
|  | Tiệc cưới nhà trai | Di chuyển ra KS | 10:25 | 10:45 | 00:20 |  |
|  |  | Đón khách & Chụp ảnh | 10:45 | 11:30 | 00:45 |  |
|  |  | Lễ | 11:30 | 12:00 | 00:30 |  |
|  |  | Tiệc | 12:00 | 13:30 | 01:30 |  |

## 5.2 Kịch bản tiệc cưới (hội trường)

Mỗi tiết mục có thời lượng; giờ bắt đầu/kết thúc nối tiếp nhau. Mỗi dòng giao việc cho **MC, điều phối viên, màn LED, đèn, nhạc**.

| Phần | Hoạt động | Chi tiết | Thời lượng | Start | End | Time | MC | Điều phối viên | LED | Đèn | Nhạc |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Đón khách | Đón khách mời | Bố mẹ, cô dâu chú rể chào khách, chụp ảnh<br>Khách mời chụp ảnh checkin, viết lời chúc | 00:25 | 11:00 | 11:25 | 00:25 | MC khuấy động, nhắc nhở mọi người ổn định chỗ ngồi | Điều phối chụp ảnh, xếp chỗ | Slide opening | Sáng |  |
| Lễ | Video ăn hỏi | Video recap lễ ăn hỏi | 00:05 | 11:25 | 11:30 | 00:05 | Trống | Chuẩn bị đèn, video | Video ăn hỏi | Tắt đèn sân khấu + hội trường |  |
|  | MC khai lời | MC khai mạc, gửi lời chào, giới thiệu | 00:02 | 11:25 | 11:27 | 00:02 | MC khai mạc, gửi lời chào, giới thiệu | Chuẩn bị đèn, âm thanh, slide | Background ảnh cưới tĩnh | Sáng đèn sân khấu, hội trường tối |  |
|  | Chú rể xuất hiện | Chú rể đi từ dưới lên trước | 00:03 | 11:27 | 11:30 | 00:03 | MC giới thiệu chú rể, chú rể đi từ dưới lên | Chuẩn bị đèn, âm thanh, slide | Background ảnh cưới tĩnh | Sáng đèn sân khấu, hội trường tối |  |
|  | Video: Our story | Video câu chuyện CD-CR | 00:08 | 11:30 | 11:38 | 00:08 | MC dẫn lời mọi người bắt đầu theo dõi video câu chuyện tình yêu của cô dâu - chú rể | Chuẩn bị đèn, video | Video | Tắt đèn sân khấu + hội trường |  |
|  | Cô dâu và bố bước vào |  | 00:03 | 11:38 | 11:41 | 00:03 | Video kết thúc: MC dẫn dắt hoạt động cô dâu và bố dâu đi lên |  | Background ảnh cưới tĩnh | 1 đèn follow CR, 1 đèn follow CD<br>Tắt đèn sân khấu + hội trường |  |
|  | CDCR chào khán giả | CDCR cúi chào mọi người, mọi người vỗ tay | 00:01 | 11:41 | 11:42 | 00:01 | MC giới thiệu cô dâu - chú rể | Chuẩn bị pháo, nhạc | Background ảnh cưới tĩnh | Sáng đèn sân khấu, hội trường tối |  |
|  | CDCR trao nhẫn | CD CR trao nhẫn cưới | 00:02 | 11:42 | 11:44 | 00:02 | MC dẫn lời, chúc phúc | Chuẩn bị đèn follow, nhạc | Background ảnh cưới tĩnh | Đèn follow CDCR, sáng sân khấu |  |
|  | CDCR thực hiện nghi lễ | CD-CR thực hiện hoạt động cùng rót gạo | 00:02 | 11:44 | 11:46 | 00:02 | MC dẫn lời, ý nghĩa cùng góp gạo thổi cơm xây dựng hạnh phúc gia đình | Chuẩn bị nhạc | Background ảnh cưới tĩnh | Sáng đèn sân khấu, hội trường tối |  |
|  | Bố mẹ cô dâu, chú rể chia sẻ | Bố mẹ đi lên phát biểu chia sẻ, gửi lời chúc | 00:05 | 11:46 | 11:51 | 00:05 | MC giới thiệu song thân, dẫn dắt bố mẹ lên sân khấu và chia sẻ | Chuẩn bị nhạc | Background ảnh cưới tĩnh | Sáng đèn sân khấu, hội trường tối |  |
|  | Cắt bánh, Rót rượu, khai tiệc | CD-CR cắt bánh, lễ tân mang ly rượu vào gia đình nâng ly khai tiệc | 00:02 | 11:51 | 11:53 | 00:02 | MC dẫn lời khai tiệc | Chuẩn bị nhạc | Background ảnh cưới tĩnh | Sáng sân khấu, tắt ở dưới |  |
| Tiệc |  |  | 01:30 | 11:53 | 13:23 | 01:30 | Trống | Chuẩn bị nhạc | Slide ảnh cưới | Sáng sân khấu, sáng ở dưới |  |
|  | Văn nghệ |  | 00:05 | 11:53 | 11:58 | 00:05 | Trống | Phối hợp với đội violin | Slide ảnh cưới | Sáng sân khấu, sáng ở dưới |  |
|  | Ăn tiệc, cô dâu chú rể đi bàn |  | 01:30 | 11:58 | 12:08 | 00:10 |  | Chuẩn bị âm thanh | Slide ảnh cưới/ video ăn hỏi | Sáng sân khấu, sáng ở dưới |  |
|  | Chơi trò chơi |  | 00:15 | 12:08 | 12:13 | 00:05 | MC dẫn phần game theo lời dẫn tham khảo | Chuẩn bị âm thanh phần game | Slide game | Sáng sân khấu, sáng ở dưới |  |
|  | Ăn tiệc, cô dâu chú rể đi bàn |  | 01:00 | 12:13 | 12:43 | 00:30 |  | Chuẩn bị âm thanh | Slide ảnh cưới/ video ăn hỏi | Sáng sân khấu, sáng ở dưới |  |
|  | Rút/ném hoa cưới | Rút/ném hoa cưới cho các bạn gái độc thân | 00:05 | 12:43 | 12:48 | 00:05 | MC dẫn theo lời dẫn tham khảo | Chuẩn bị âm thanh phần Rút hoa cưới |  |  |  |
|  | Cô dâu, chú rể chào khách |  | 00:30 | 12:48 | 13:18 | 00:30 | Trống |  | Slide ảnh cưới | Sáng sân khấu, sáng ở dưới |  |

## 6. Nhạc cưới

60 bài: Việt Nam 29, US-UK 25, Kpop 6. Cột *Downloaded* đánh dấu đã tải.

| STT | Tên bài hát | Ca sĩ | Ngôn ngữ | Link | Downloaded |
|---|---|---|---|---|---|
| 1 | Lễ đường | Kai Đinh | Vietnam | LỄ ĐƯỜNG của Hải Long & Salim / KAI ĐINH / Official MV | ✓ |
| 2 | Ngày này, Người con gái này | Vũ Cát Tường | Vietnam | NGÀY NÀY, NGƯỜI CON GÁI NÀY / VŨ CÁT TƯỜNG ft. BÍ ĐỎ | ✓ |
| 3 | Chăm Em Một Đời | Đức Phúc | Vietnam | CHĂM EM MỘT ĐỜI - ĐỨC PHÚC x KAI ĐINH x KEWTIIE / OFFICIAL MUSIC VIDEO / VALENTINE 2025 | ✓ |
| 4 | Ngày Chung Đôi | Văn Mai Hương | VIetnam | Ngày Chung Đôi - Văn Mai Hương | ✓ |
| 5 | Rồi Tới Luôn | Nal | Vietnam | Rồi Tới Luôn - Nal (MV Audio Lyric Official ) |  |
| 6 | Ngày Tuyệt Vời Nhất | Rhymastic | VIetnam | Ngày Tuyệt Vời Nhất |  |
| 7 | Dancing In The Dark | Soobin | VIetnam | SOOBIN - Dancing In The Dark / 'BẬT NÓ LÊN' Album (Official MV) |  |
| 8 | Bầu Trời Rực Rỡ | Ngô Lan Hương | VIetnam | Nhạc Phim Đi Giữa Trời Rực Rỡ Remix - DBEOS REMIX |  |
| 9 | Tát nước đầu đình | Link Lee | Vietnam | https://www.youtube.com/watch?v=6vGvIqeGxPc |  |
| 10 | Má hồng | Anh Thư | Vietnam | https://www.youtube.com/watch?v=MAOwPl6wB68 |  |
| 11 | Kén Cá Chọn Canh | Hòa Minzy x Tuấn Cry x Masew | Vietnam | https://www.youtube.com/watch?v=8UwKhtdB3sQ |  |
| 12 | THEO EM VỀ NHÀ | NGỌC MAI | Vietnam | https://www.youtube.com/watch?v=Yvk3dCYAq9M |  |
| 13 | XỨNG ĐÔI CƯỚI THÔI | LÊ THIỆN HIẾU | Vietnam | https://www.youtube.com/watch?v=BnfaIDwb-y0 |  |
| 14 | Say Yes (Vietnamese Version) | Ogenus | Vietnam | https://www.youtube.com/watch?v=djCMhhivZK8 |  |
| 15 | Mãi Mãi Bên Nhau | Noo Phước Thịnh | Vietnam | https://www.youtube.com/watch?v=R_mhhJNGewg |  |
| 16 | CƯỚI ĐI | 2T ChangC ( Prod. So Hi x Flowz ) | Vietnam | https://www.youtube.com/watch?v=jdzj6tYAnjY |  |
| 17 | Em Ơi | Vũ Cát Tường ft. Hakoota | Vietnam | https://www.youtube.com/watch?v=wgI3q4qcQ24 |  |
| 18 | Hơn Cả Yêu | Đức Phúc | Vietnam | https://www.youtube.com/watch?v=YeiaMdi4uiw |  |
| 19 | Cưới Nhau Đi Yes I Do | Bùi Anh Tuấn ft Hiền Hồ | Vietnam | https://www.youtube.com/watch?v=DuEntVujr5U |  |
| 20 | Cầu Hôn | Văn Mai Hương | Vietnam | VĂN MAI HƯƠNG - CẦU HÔN (OFFICIAL MUSIC VIDEO) | ✓ |
| 21 | Bài này không để đi diễn | Anh Tú | Vietnam | Bài này không để đi diễn / Anh Tu Atus x @DieuNhiOfficial Wedding |  |
| 22 | Ta Là Của Nhau | Đông Nhi | Vietnam | Ta Là Của Nhau / Đông Nhi ft. Ông Cao Thắng / Yeah1 Superstar (Official Music Video) |  |
| 23 | Tràn Bộ Nhớ | Dương Domic | Vietnam | https://www.youtube.com/watch?v=qRuSS93OEfw |  |
| 24 | Ngày Đầu Tiên | Đức Phúc | Vietnam | https://www.youtube.com/watch?v=R6aQJWWWTy4 |  |
| 25 | CHỈ CẦN CÓ NHAU | VŨ CÁT TƯỜNG | Vietnam | https://www.youtube.com/watch?v=_NyX-60GWDM |  |
| 26 | Yêu em | Hà Anh Tuấn, Phương Linh | Vietnam | https://www.youtube.com/watch?v=T56vvH9XbSM |  |
| 27 | Một đời | 14 Casper & Bon Nghiêm | Vietnam | https://www.youtube.com/watch?v=JgTZvDbaTtg |  |
| 28 | Hẹn Gặp Em Dưới Ánh Trăng | HURRYKNG, HIEUTHUHAI, MANBO | Vietnam | https://www.youtube.com/watch?v=m5PfK1YIFqc |  |
| 29 | Lưu Số Em Đi | ( HUVA Remix ) - Huỳnh Văn x Vũ Phụng Tiên | Vietnam | https://www.youtube.com/watch?v=hiBsdIXThQM |  |
| 30 | Photograph | Ed Sheeran | US UK | https://www.youtube.com/watch?v=nSDgHBxUbVQ |  |
| 31 | a thousand years | Christina Perri | US UK | https://www.youtube.com/watch?v=NZGHXy1IAHM |  |
| 32 | Marry You | Bruno Mars | US UK | Bruno Mars - Marry You (Official Lyric Video) | ✓ |
| 33 | Love Me Like You Do | Ellie Goulding | US UK | https://www.youtube.com/watch?v=725WlG1idPc | ✓ |
| 34 | Love Someone | Lukas Graham | US UK | https://www.youtube.com/watch?v=dN44xpHjNxE |  |
| 35 | Enchanted | Taylor Swift | US UK | https://www.youtube.com/watch?v=igIfiqqVHtA |  |
| 36 | Lover | Taylor Swift | US UK | https://www.youtube.com/watch?v=cvUAzpn48xA |  |
| 37 | Love Story | Taylor Swift | US UK | https://www.youtube.com/watch?v=8xg3vE8Ie_E |  |
| 38 | Daylight | Maroon 5 | US UK | https://www.youtube.com/watch?v=ZxcGPnOcDSQ |  |
| 39 | Counting Stars | OneRepublic | US UK | https://www.youtube.com/watch?v=hT_nvWreIhg |  |
| 40 | Sweet but Psycho | Ava Max | US UK | https://www.youtube.com/watch?v=00gGJ8BuWe0 |  |
| 41 | How Long Will I Love You | Ellie Goulding | US UK | About Time - How Long Will I Love You |  |
| 42 | Fallin' All In You | Shawn Mendes | US UK | https://www.youtube.com/watch?v=D5P1R6CRsoM |  |
| 43 | Lover | Taylor Swift - Feat. Shawn Mendes | US UK | https://www.youtube.com/watch?v=b5Zay_Hd_7Q |  |
| 44 | Strawberry & Cigarettes | Troye Sivan | US UK | https://www.youtube.com/watch?v=XTJKSjqmCpk |  |
| 45 | The Way I Loved You | Taylor Swift | US UK | https://www.youtube.com/watch?v=wXpz9vmWEC4 |  |
| 46 | I Lay My Love on You | Westlife | US UK | https://www.youtube.com/watch?v=Xl2Rb3wuPmU |  |
| 47 | 24/7, 365 | elijah woods | US UK | https://www.youtube.com/watch?v=-h_yBTriuaY |  |
| 48 | Ennie Minnie | Justin Bieber | US UK | Sean Kingston, Justin Bieber - Eenie Meenie (Official Video) |  |
| 49 | River Flow In You | Yiruma | US UK | ☁River Flows In You│Smooth & Relaxing 🎧 (Violin,Cello&Piano ver.) |  |
| 50 | Canon in D | Pachellbell | US UK | Canon in D (Pachelbel)🎵Violin,Cello&Piano |  |
| 51 | I think they call this love | Cover | US UK | I Think They Call This Love (Cover) |  |
| 52 | How long will I love you | Cover | US UK | [Vietsub+Kara] How long will I love you (About Time OST) | ✓ |
| 53 | LOVE ME MORE | THE SHEEP | US UK | THE SHEEP / LOVE ME MORE / ORIGINAL - YouTube |  |
| 54 | Turn The Page | Sam Lin | US UK | Sam Lin -【Turn The Page】(audio) |  |
| 55 | Wedding Dress | Taeyang | Kpop | TAEYANG - WEDDING DRESS M/V [HD] |  |
| 56 | I Need a Girl | Taeyang, GD | Kpop | https://www.youtube.com/watch?v=VuknJzeqXZM |  |
| 57 | Drawer | 10CM | Kpop | https://www.youtube.com/watch?v=QQpyivsdFtM |  |
| 58 | Yours | Raiden X CHANYEOL | Kpop | https://www.youtube.com/watch?v=N2dsnGc7TFk |  |
| 59 | LET'S NOT FALL IN LOVE | BIGBANG | Kpop | https://www.youtube.com/watch?v=9jTo6hTZmiQ |  |
| 60 | YOU AND I | PARK BOM | Kpop | https://www.youtube.com/watch?v=64VZUNTmGQM |  |
