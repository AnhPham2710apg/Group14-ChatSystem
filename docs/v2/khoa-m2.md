# V2 M2 — Hoạt động, báo cáo spam và quản lý nhóm

Mốc bàn giao 05/12/2026. Nhánh tích hợp `feature/v2-khoa-m2` ghép auth/TLS, Admin M1, C01/C02/C04, G01/G02 và runner PostgreSQL 16. Tài liệu này dùng với schema V1, seed thử và các migration chuẩn trong `script/v2-migrations`.

| Issue | Luồng triển khai |
|---|---|
| [B06 #109](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/109) | `APP.OPEN` ghi một lượt cho mỗi cặp user và UUID khởi chạy. Admin lọc hoạt động theo khoảng ngày và ngưỡng lượt mở. Mỗi dòng đếm lượt mở và số người hoặc nhóm khác nhau mà tài khoản đã gửi tin. Biểu đồ năm đếm tài khoản có lượt mở theo từng tháng và trả đủ 12 tháng. |
| [B07 #110](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/110) | Người dùng gửi báo cáo từ hội thoại trực tiếp. Server yêu cầu đã nhận tin nhắn từ người bị báo cáo, kiểm tra lý do, giới hạn tần suất và chống trùng trong chu kỳ mở khóa. Admin lọc, sắp xếp, bỏ qua hoặc khóa tài khoản và lưu thời điểm xử lý. |
| [G03 #121](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/121) | Server xử lý thêm, loại, rời, tham gia lại, đổi quyền và kế nhiệm OWNER trong giao dịch PostgreSQL. Lệnh dùng danh tính phiên. Người rời vẫn đọc được phần lịch sử cho phép. Khi tham gia lại, mốc đọc bắt đầu sau tin nhắn hiện tại. Nhóm đóng khi hết người đủ điều kiện kế nhiệm. |
| [G04 #122](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/122) | Cửa sổ `Nhóm chat` gọi API thật cho danh sách, chi tiết và thao tác. Admin xem tên, ngày tạo, mã hóa, trạng thái và thành viên. Event sau commit làm mới view và cập nhật quyền thao tác. Một cửa sổ hội thoại dùng chung C01/C04 để mở luồng gửi báo cáo B07. |

Thời điểm của `APP.OPEN` là lúc server nhận kết nối dùng để gửi sự kiện. Client chủ động kết nối lúc mở cửa sổ đăng nhập, gửi UUID sau khi xác thực và tái sử dụng UUID nếu thử lại. Khi server chưa kết nối được ở lần mở đầu, thời điểm ghi nhận dựa trên lần kết nối thành công sau đó. Khoảng ngày của báo cáo dùng múi giờ `Asia/Ho_Chi_Minh`; ngày kết thúc là cận loại trừ ở API.

B07 giới hạn 10 báo cáo mới trong 10 phút cho mỗi người gửi. Gửi lại cùng cặp tài khoản trong một chu kỳ mở khóa trả về ID báo cáo đã có.

## Chạy kiểm thử local

Cần JDK 21 và PostgreSQL 16. Runner tạo và dừng cụm PostgreSQL riêng, kiểm các migration chạy lại, rồi sao chép seed sạch cho từng bộ kiểm thay đổi dữ liệu. Dùng `-WithUi` để chạy thêm kiểm thử JavaFX native trên Windows.

```powershell
.\scripts\verify-jdbc.ps1 -PostgresBin 'C:\Program Files\PostgreSQL\16\bin' -Check M2

.\scripts\verify-jdbc.ps1 -PostgresBin 'C:\Program Files\PostgreSQL\16\bin' -Check M2 -WithUi `
    -JavaFxModules '<thu-muc-javafx-sdk>\lib' -JavaFxNative '<thu-muc-javafx-native>'
```

- `M2NetworkCheck` chạy qua TLS loopback với PostgreSQL thật. Ca kiểm gồm dedupe `APP.OPEN`, người chỉ chat, tháng trống, báo cáo trực tiếp và chu kỳ mở khóa, quyền nhóm, kế nhiệm, lịch sử khi rời/tham gia lại và event theo quyền.
- `M2UiCheck` dùng hai kết nối User và một kết nối Admin. Ca kiểm mở view thật, đổi tên và vai trò, thu hồi quyền, biểu đồ 12 tháng và gửi báo cáo từ một hội thoại trực tiếp để Admin thấy.
- Để xem thủ công, khởi động `ServerMain` với CSDL demo V2. Từ `UserApp` mở `Nhóm chat` và `Hội thoại thật`. Từ `AdminApp` mặc định mở `Hoạt động`, `Biểu đồ hoạt động`, `Báo cáo spam` hoặc `Nhóm chat`. Khi thêm thành viên, dùng ID tài khoản hiển thị ở chi tiết hội thoại trực tiếp hoặc trong danh sách tài khoản của Admin demo.

Kết quả local ngày 01/12/2026 trên PostgreSQL 16 và JavaFX 21.0.2. `M2NetworkCheck` đạt 49 ca và `M2UiCheck` đạt 14 ca. Các bộ hồi quy auth, TLS tài khoản, hội thoại, tin nhắn, lịch sử, G02 và Admin M1 trong cùng lệnh cũng đạt. Runner đã dừng cụm thử sau khi chạy.

## Điểm còn phụ thuộc khi tích hợp

- [G05 #123](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/123) chưa có mặt trên nhánh kiểm thử. B06 đã kiểm số liệu nhóm qua dữ liệu tin nhắn `GROUP` trong PostgreSQL. Khi G05 được ghép, cần chạy lại với tin nhóm gửi từ client, xác nhận tiếp nhận tin sau khi đổi thành viên và đối chiếu số liệu Admin.
- Kết quả kiểm thử là trên bản ghép local. CI GitHub và nghiệm thu trên `dev` cần chạy lại khi nhóm chốt các nhánh phụ thuộc, gồm [#142](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/142) và [#147](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/147).
