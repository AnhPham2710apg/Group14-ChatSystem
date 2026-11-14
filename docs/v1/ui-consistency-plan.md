# Kế hoạch đồng bộ giao diện V1 theo phong cách chat của Minh

Ngày 08/11/2026. Nền khảo sát `dev` tại `dba0cf1` sau PR #37–#41. Cập nhật 11/11: theme, form, social, Admin/User shell đã triển khai trên feature/shared-javafx-ui; xem shared-ui-handoff.md. Bản kế hoạch gốc bên dưới là mốc trước triển khai; native keyboard/DPI và nghiệm thu nhóm vẫn còn chờ. Nhánh kế hoạch `docs/ui-consistency-plan`; triển khai trên nhánh UI riêng từ dev mới nhất, không ghép vào nhánh DB/PR #53.

## Mốc tham chiếu và hiện trạng

Nguồn chính: `docs/UI-CSS-GUIDELINES.md` (quy ước chung của repo), `common/styles/tokens.css`, `user/styles/user-style.css`, `main-chat.fxml`, `MainChatController.styled`, ảnh chat/dialog của Minh trong `docs/screenshots/user/`. Không mặc định tài liệu chung là tài liệu chỉ của Minh.

Đã xem chi tiết ảnh chat cá nhân, tạo nhóm của Minh; đăng ký của Anh; hoạt động và thành viên/quản trị viên nhóm của Khoa. Đã đọc CSS của cả ba phần, controller/dialog, cấu hình cửa sổ và FXML chính. Đây là đối chiếu source/ảnh đã lưu, chưa phải kiểm tra toàn bộ UI đang chạy sau thay đổi.

| Phần | Hiện trạng xác minh | Hướng đồng bộ |
|---|---|---|
| Minh: chat và dialog | Rail teal #0f4f4c rộng 68 logical px; bề mặt trắng/xám, avatar/selection teal nhạt, icon nét SVG; dialog app-dialog có nút/input bo 10 | Mốc thẩm mỹ và hành vi; giữ nhận diện chat, chỉ tách style chung và sửa lỗi phát sinh nếu có |
| Anh: 14 trang A | Đã có lưới form/bộ lọc thích ứng, nhãn và trạng thái mẫu; panel bo 6, nút/input bo 5; rail ink kiểu gallery | Giữ cấu trúc nhóm mật khẩu/cá nhân, chuyển diện mạo control/panel/dialog theo chuẩn Minh |
| Khoa: Admin 6 trang | Rail ink, panel bo 10; bảng gần mặc định, dialog thành viên chưa dùng app-dialog; đã sửa bộ lọc nhỏ và cuộn ngang | Dùng chuẩn nút/field/dialog/bảng chung; bảo toàn danh sách theo nhóm và các nhãn vừa sửa |
| Khoa: social 3 tab + spam | Import toàn bộ user-style.css; cùng sắc teal nhưng rail riêng rộng 96, CSS social và dialog tồn tại riêng | Tách phụ thuộc vào CSS chat; dùng avatar/tab/field/dialog chung, thống nhất rail khi ghép vào User |
| Khung AdminApp cũ | Có sidebar/menu/controller riêng ngoài các preview, còn emoji trong menu | Phải đưa vào inventory và kiểm tra để app chạy thật không khác ảnh gallery; thay icon khi ghép menu |

Ảnh Minh đã xem có kích thước 1680×1050 trong khi scene code là 1120×700; không lấy kích thước bitmap làm kích thước CSS hoặc kết luận font lớn hơn. Baseline phải ghi cả scene size, kích thước cửa sổ và output scale.

## Chuẩn hình thức đề xuất

- Giữ palette chung; bổ sung token có nghĩa cho rail teal, selection teal nhạt, avatar nhạt và màu chữ trên rail đang lặp ở CSS Minh/Khoa. Không đổi tất cả bề mặt sang teal hoặc tự tạo palette mới.
- Segoe UI 13 logical px cho nội dung chính; chữ phụ thường 12; tiêu đề trang 24, tiêu đề cụm 18, tiêu đề dialog khoảng 17 theo Minh. Caption 11 chỉ dùng cho metadata ngắn, không dùng cho nhãn form chính. Kiểm tra tiếng Việt đủ dấu.
- Nhịp khoảng cách 4/8/12/16/20/24; form giữ gap 14–16 nếu cần khớp nhóm trường; padding trang 20–24, dialog khoảng 24. Không dùng lookup color như biến CSS cho size/font/spacing; ghi giá trị trong class thành phần.
- Control chữ cao tối thiểu 36, mục tiêu 36–40 theo nội dung; rail icon 44. Nút/input bo khoảng 10, panel 10–12; avatar tròn, bubble/composer giữ bo riêng của chat.
- Hành động chính teal, phụ nền trung tính, hủy nền nhẹ; nguy hiểm dùng đỏ và nhãn rõ. Chuẩn hóa hover/focus/disabled/default/error/selected, không chỉ chuẩn hóa màu bình thường.
- Bảng thống nhất header, padding, màu hàng chọn, focus và trạng thái rỗng. Cho phép cuộn ngang trong bảng có nhiều cột; không kéo ngang cả trang hoặc ép cột đến mất nhãn.
- Màu biểu đồ thống nhất palette, axis/grid/tooltip đọc được; chọn năm/giá trị vẫn có nhãn dữ liệu minh họa theo V1.

Các kích thước trên là mục tiêu bắt đầu; chốt sau màn hình mẫu đối chiếu cùng logical size. Không coi các pixel bitmap đã render là token.

## Kiến trúc CSS cần đạt

```text
common/styles/tokens.css       màu ngữ nghĩa
common/styles/base.css         font nền tảng, focus và mặc định có phạm vi rõ
common/styles/components.css   button, field, panel, tab, avatar, trạng thái, table
common/styles/dialogs.css      app-dialog và các biến thể
user/styles/user-style.css     bố cục/chi tiết riêng chat
user/styles/social-preview.css bố cục riêng social
admin/styles/admin-style.css   bố cục riêng Admin
preview/*/*.css                shell gallery và khác biệt phục vụ preview
```

- Tách nguyên tắc của `MainChatController.styled` thành helper dialog chung khi nhiều nơi cần: stylesheet, owner, header, tiếng Việt, class primary/danger. Giữ ButtonType/ButtonData, kết quả và hành vi cancel; không thay bằng helper sửa mù mọi dialog.
- Mỗi scene/dialog có đường nạp theme rõ ràng; CSS màn hình không import toàn bộ CSS màn hình khác. Cần kiểm tra popup ComboBox/DatePicker/menu vì chúng không chỉ là con trực tiếp của panel chính.
- `.sidebar` hiện là nền trắng trong User nhưng nền tối trong Admin: đổi thành class có phạm vi như `.user-conversation-sidebar` và `.admin-sidebar`; kiểm kê mọi lookup trước đổi tên.
- `.primary`, `.danger`, `.label`, `.button` đang có nhiều định nghĩa rộng. Chuẩn hóa biến thể control cụ thể (`.button.primary`, `.button.danger`…) và scope override theo root, tránh stylesheet scene khác ghi đè ngoài ý muốn.
- Chuyển style chung đang nằm trong tokens.css sang base/components theo một thay đổi đồng bộ các consumer; không xóa rule cũ trước khi những scene dùng nó đã được chuyển.
- Giữ `fx:id`, onAction và callback đang hoạt động. Chỉ sửa controller cho style/dialog/sizing/điều hướng preview cần thiết; backend/DB không nằm trong thay đổi UI.

## Trình tự triển khai và điểm kiểm tra

| Bước | Việc thực hiện | Đầu ra / điều kiện chuyển bước |
|---|---|---|
| 1. Baseline | Chạy từ dev sạch; inventory A01–A13 (14 trang), B01–B10, C01–C08 và AdminApp cũ; ghi đường dẫn route, CSS, ảnh, trạng thái | Bảng inventory đã kiểm chứng; ảnh trước thay đổi cùng scene/DPI; lưu mốc V1 hiện có |
| 2. Theme nền và mẫu | Tách shared CSS/helper với class tương thích; làm mẫu một form Anh, một social tab Khoa, một dialog Khoa và so với dialog/chat Minh | Bốn mẫu đọc được, cùng font/spacing/control; không đổi hình thức chat ngoài mục tiêu; rà cảnh báo CSS |
| 3. Chuyển phần Anh | Áp dụng shared components cho 14 trang, nhãn/lỗi/nút, datepicker/combo/table; giữ lưới mật khẩu/xác nhận, DOB/gender và adaptive form | Kiểm tra đủ page/state/route bằng check hiện có; ảnh mới đối chiếu bản mẫu |
| 4. Chuyển phần Khoa | Social tabs/rail/avatar/actions/spam và 6 trang Admin/charts/dialog; xử lý bảng/field/default skin, dùng lại helper | Không mất lọc mẫu/lời mời/dialog thành viên; không tái diễn nhãn bị `...`; đồ thị đủ 12 tháng |
| 5. Đồng bộ shell/điểm nối V1 | User dùng một rail theo Minh, social/profile vào vùng nội dung; Admin dùng một shell có menu nối view A/B. Login/register/reset có khung auth gọn; gallery là công cụ kiểm tra riêng | Chốt các điểm nối tại #19/#45; đổi màn hình/quay lại không làm mất draft chat hoặc mẫu ngoài dự kiến; menu có active state rõ |
| 6. Nghiệm thu | Chạy regression, xem ảnh toàn bộ, kiểm tra native keyboard/DPI; cập nhật guideline/ma trận/ảnh báo cáo | Có PR, kết quả kiểm tra theo commit và review thành viên; không đánh Done task chỉ vì đã đổi màu |

Bước 2–4 có thể đồng bộ diện mạo trước khi bước 5 hoàn tất. Không dùng gallery có menu mã A/B làm màn hình User cuối; vẫn giữ gallery để nghiệm thu các trạng thái V1. Điều hướng ở bước 5 là preview V1, không giả lập thành công đăng nhập/server hoặc email thật.

## Cửa sổ và bố cục desktop

- Shared policy dựa trên visual bounds của màn hình, không vượt vùng làm việc. Giữ mốc chat 1120×700 khi đủ chỗ; mức 1000×660 để đối chiếu desktop gọn. Không ép một minimum cho mọi loại nội dung trước khi đo.
- Bảo toàn mức nhỏ đang hỗ trợ: Anh 860×540, Admin Khoa 900×620, User/social 960×600; đo cả scene bên trong sau khi trừ title bar/border. Nếu cần thay minimum phải kèm lý do và ảnh.
- Chat hẹp: ưu tiên vùng hội thoại/soạn tin; panel thông tin có thể thu gọn theo chính sách rõ và người dùng mở lại được. Không để rail + danh sách + details chiếm hết khung chat.
- Form dài cuộn dọc, action tới được bằng chuột/phím; form hai cột tự xuống một cột theo width có sẵn. Bảng có scrollbar nội bộ; dialog bám owner và nằm trong vùng làm việc.

## Kiểm tra và tiêu chí chấp nhận

1. Maven build + CI đúng head; FXML tất cả route nạp được; không có cảnh báo CSS/resource mới từ stylesheet thay đổi.
2. Chạy `AnhPreviewCheck`, `AdminStatsReviewCheck` và kiểm tra social/chat hiện có; giữ mục đích assertion, chỉ cập nhật selector khi class đổi có chủ đích. Bổ sung test cho rủi ro thật: CSS leakage giữa scene/dialog, popup selection, default/danger button và dialog owner.
3. Ảnh đủ 14 trang A, 6 trang Admin B, 3 tab social, spam, các trạng thái C01–C08 và khung Admin cũ nếu còn là entrypoint. So sánh cùng scene/output scale; xem thêm chuỗi tiếng Việt dài, bảng rỗng, lỗi/thành công và hàng được chọn.
4. Thử resize ở default, compact và minimum từng entrypoint; OS scale 100/125/150% cần chạy native, không chỉ phóng ảnh snapshot. Không tuyên bố đã kiểm tra DPI/Tab nếu mới render ảnh tự động.
5. Native Tab/Shift+Tab, Enter/Esc, focus nhìn thấy, đóng/hủy dialog, mở popup và cuộn tới action. Màu trạng thái luôn có nhãn/icon. Contrast kiểm tra trên cặp chữ/nền thực tế.
6. Sau ghép shell: chuyển chat → social → chat/profile, giữ đúng trạng thái mẫu; route Admin tới đúng view A/B; không rò style của sidebar/dialog sang màn hình khác.
7. Cập nhật UI-CSS-GUIDELINES với class catalogue, thứ tự import, helper usage, sizing và ảnh. Ảnh báo cáo #27 phải theo source cuối, không giữ ảnh UI cũ làm hiện trạng.

## Cách chia PR và người review đề xuất

- PR 1: shared theme/dialog + chuyển các consumer tối thiểu để không mất style. Có mẫu đối chiếu, Minh review nhận diện và dialog, Khoa review tác động bảng/social.
- PR 2: hoàn tất diện mạo A/B và các regression. Anh điều phối thay đổi; Khoa đối chiếu nội dung B, Minh kiểm tra không lệch chat.
- PR 3: shell/điều hướng V1, sizing và bộ ảnh/tài liệu cuối. Thực hiện sau khi các owner xác nhận điểm nối #19/#45; có thể tách khỏi PR diện mạo để review rõ phạm vi.
- Mỗi PR base dev, cần review khác tác giả trước merge theo CONTRIBUTING. Chưa tạo issue/assign mới trong bước lập kế hoạch này. Không đưa thay đổi vào PR DB #53.
- Tất cả thuộc chuẩn bị V1 trước đóng gói #30; lưu tag/ZIP V1 riêng trước nghiệp vụ V2. Ưu tiên shared components và dialog, rồi màn hình, sau đó shell; tránh sửa CSS độc lập ba nhánh cùng lúc.

## Nguồn kỹ thuật và giới hạn

- [JavaFX 21 CSS Reference](https://openjfx.io/javadoc/21/javafx.graphics/javafx/scene/doc-files/cssref.html): cascade/scope, scene graph, property lookup và parser warnings.
- [JavaFX 21 Dialog](https://openjfx.io/javadoc/21/javafx.controls/javafx/scene/control/Dialog.html): DialogPane, ButtonType, owner và kết quả dialog.
- UI/UX Pro Max được dùng để rà nguyên tắc component/dialog. Kết quả search có hướng dẫn cho JavaFX 26/AtlantaFX, không áp dụng thư viện hoặc API đó vào repo JavaFX 21.0.2; kiểm tra kỹ thuật dựa trên tài liệu 21 ở trên.
