# Rà soát UI User/Admin bổ sung — 08/12/2026

Yêu cầu: rà các chỗ chưa đồng bộ, cột bảng/nút bị cắt; nền button trắng hơn, giữ các chức năng thật. Tiếp tục giữ shell, palette teal và font V1 theo [đối chiếu rules](ui-usability-2026-12-08.md). Không có thêm quy định riêng của giảng viên được người dùng cung cấp. Nút phụ trắng, nút chính teal, thao tác nguy hiểm có chữ và viền đỏ; icon/rail/tab vẫn có kiểu riêng.

## Các điểm đã sửa

- Nút phụ và nút hủy trong dialog dùng nền trắng; hover dịu. Ô nhập có viền trung tính; dropdown có vùng mũi tên riêng. Focus, disabled và nút chính vẫn phân biệt được.
- Các trang Admin M2 bỏ padding inline 10px để dùng chung 24px với các trang còn lại. Nút áp dụng bộ lọc có kiểu primary chung. Mũi tên sắp xếp trên header nhạt dùng màu chữ tối.
- Admin dùng chung viewport cuộn dọc khi cửa sổ thấp; bảng vẫn cuộn ngang riêng. Mỗi bảng có chiều cao tối thiểu 180px để không co đến mức chỉ còn tiêu đề/thanh cuộn. Bảng nhóm và bảng thành viên đều giữ được hàng dữ liệu.
- Trang nhóm User cho nhóm nút tạo/làm mới xuống dòng khi thiếu chỗ; phân biệt tạo nhóm với loại thành viên/rời nhóm; placeholder tiếng Việt và tiêu đề nhóm dài có thể xuống dòng. Social phân biệt Chat/Đồng ý/Kết bạn với Chặn/Hủy kết bạn; AI phân biệt thao tác Dùng gợi ý, vẫn mặc định đóng bằng icon.
- Bảng Admin M2 dùng nhãn trạng thái/vai trò tiếng Việt giống các trang khác, không sửa giá trị server. Form Admin thêm/sửa dùng dropdown giới tính tiếng Việt, vẫn gửi MALE/FEMALE/OTHER; dialog đặt mật khẩu có nhãn/heading rõ.

## Phạm vi kiểm

User: đăng nhập, đăng ký, quên mật khẩu (mở/hủy), hồ sơ và đổi mật khẩu; DIRECT, tìm/lịch sử/giữ nháp, GROUP và khoảng lịch sử rời/vào lại; danh bạ, lời mời/chặn; quản lý nhóm, spam, AI consent/cancel/stale response và lỗi kết nối theo các suite hiện có. Không gửi email hoặc gọi Gemini thật trong các lượt này.

Admin: bảy trang bảng chính ở chiều rộng 900 và 1280, bảng bạn bè của một user, bảng thành viên nhóm, hai biểu đồ qua regression; tiêu đề render đầy đủ và cuộn tới cột cuối khi có dữ liệu. Kiểm cửa sổ thấp 460px, menu/đăng xuất, chiều cao bảng và cuộn dọc. Mở/hủy dialog thêm/sửa/đặt mật khẩu, kiểm nền nút phụ. Kiểm tạo/sửa tài khoản thực qua form và đối chiếu PostgreSQL trong DB tạm độc lập, không sửa tài khoản demo của người dùng.

Các số kiểm có phần trùng, không cộng thành số ca độc lập. Đây là kiểm JavaFX tự động và xem ảnh render; chưa chứng nhận nghiệm thu tay trên mọi DPI/màn hình. Các giá trị và phạm vi từng lượt ở evidence. Backend, protocol, schema, transport/service và LiveDirectPane không thay đổi trong lượt này.

## Vấn đề phát hiện trong quá trình kiểm

Giữ cả log thất bại và log cuối. Ban đầu checker đếm cả nút trong ancestor ẩn; đã sửa điều kiện kiểm. Một lượt đo thanh cuộn trước khi dữ liệu tải xong; đã bổ sung chờ fixture có dữ liệu. Khi bổ sung ScrollPane, lookup/navigation tức thì trong regression làm lộ việc tạo viewport mới mỗi trang; đã sửa production để dùng chung viewport và kiểm lại. Ảnh cửa sổ thấp cho thấy bảng co quá nhỏ; đã đặt chiều cao tối thiểu và bổ sung assertion giữ được hàng dữ liệu. Không gọi các lượt thất bại đó là PASS.

## AI và nghiệm thu của nhóm

AI hỗ trợ rà source/CSS, sửa UI, viết/chạy kiểm và xem ảnh. Thành viên cần tự review và giải thích min/pref size, fitToHeight, viewport và cuộn bảng; nhãn hiển thị khác giá trị protocol; style specificity và các trạng thái control. Không điền thay xác nhận sinh viên đã đọc hiểu hoặc đã nghiệm thu tay. Chưa merge dev/main hoặc tự approve PR.

## Kết quả cuối

Production `962c1c060e1498f361389fb8bac78126bd05ed67`: targeted UI **496 PASS**, regression chung bảy suite **260 PASS**. Maven release BUILD SUCCESS; ba role JAR và architecture/negative fixtures PASS. Packaged client PING/TLS tới demo hiện có PASS; JAR demo mới khớp build release. Secret scan không có match/candidate/skipped trong phạm vi đã ghi. CI và review theo [PR #215](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/215).

Ảnh, log, metadata và SHA256: [evidence](../ai-evidence/member1_24127014/ui-consistency-followup-2026-12-08/).
