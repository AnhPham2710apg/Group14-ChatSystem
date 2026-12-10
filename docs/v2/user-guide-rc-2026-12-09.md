# Hướng dẫn thao tác bổ sung theo candidate RC09/12

Phần hướng dẫn cho #136, đọc cùng [report](report-v2-draft.md) và [cách chạy/config](release.md). Ảnh là dữ liệu thử từ các lượt kiểm tự động đúng role JAR đã ghi hash, không phải nghiệm thu tay của sinh viên. Không hiển thị mật khẩu reset/inbox/khóa bí mật trong ảnh.

## Tài khoản và kết nối

Khởi động Server trước, User/Admin sau; mỗi role giữ JAR/lib/cert/config đúng gói. Server mới có thông tin DB và secret provider; User/Admin dùng host/port/truststore. Đăng ký từ form, đăng nhập mới vào workspace. Mở hồ sơ qua avatar, sửa rồi chọn Lưu thông tin; Hủy giữ dữ liệu đã lưu. Đổi mật khẩu dùng mật khẩu hiện tại và xác nhận; sau đổi thành công đăng nhập lại bằng mật khẩu mới.

![Hồ sơ từ User JAR](../ai-evidence/member1_24127014/full-rc-2026-12-09/account-profile.png)

Bạn bè/lời mời hỗ trợ tìm tên, đồng ý/từ chối, hủy bạn và block/unblock. Chọn đúng người trước khi mở chat hoặc tạo nhóm. Bỏ block không tự tạo lại quan hệ bạn bè. Search tin trả kết quả có thể ngoài trang đang tải; mở kết quả để định vị. Xóa toàn bộ áp dụng lịch sử phía mình; chọn một/vài dòng để ẩn riêng các dòng đó, không xóa phía người kia.

![Kết quả social sau các thao tác](../ai-evidence/member1_24127014/full-rc-2026-12-09/social-mutations.png)

## Nhóm mã hóa và thiết bị

Tạo nhóm có ít nhất một thành viên khác. Trong luồng khóa của nhóm, trao đổi fingerprint qua kênh độc lập trước khi xác minh; chỉ xác nhận khi fingerprint thực nhận khớp thiết bị dự kiến. Fingerprint sai phải bị từ chối. Hoàn tất cấp/nhận khóa epoch trước khi gửi; nội dung giải mã ở client. Không chép kho khóa riêng của người này sang tài khoản khác.

Khi thành viên bị loại rồi được mời lại, giao diện chỉ cho lịch sử trong khoảng có quyền, không hiện tin ở khoảng vắng mặt. Sau đổi thành viên/rotate, hoàn tất luồng khóa hiện hành; nếu chờ khóa hoặc xác minh thì làm theo trạng thái UI thay vì gửi lại liên tục. Historical signer có thể đã rời nhóm: đối chiếu fingerprint bằng kênh độc lập trong luồng phục hồi được cấp quyền; không coi tên người gửi là đủ tin cậy.

Giữ kho khóa local nếu mở lại cùng thiết bị. Candidate đã kiểm mở JVM mới cùng kho và khôi phục DB ở **cùng host:port**; chưa chứng nhận chuyển kho khóa sang endpoint mới. Khôi phục DB không tự khôi phục khóa riêng của client. Cần kế hoạch giữ khóa thiết bị riêng và đúng endpoint khi vận hành.

![UserApp giải mã lịch sử có quyền sau DB restore](../ai-evidence/member1_24127014/e2ee-userapp-rc-2026-12-09/member-restored.png)

## AI và reset mật khẩu

Trong chat thường, chọn sửa văn phong hoặc gợi ý trả lời, kiểm ngữ cảnh ở bước consent trước khi đồng ý gửi provider. Hủy consent giữ draft. Kết quả xuất hiện để xem; chỉ chọn Dùng gợi ý mới chép vào draft, người dùng vẫn tự quyết định Gửi. Chat mã hóa chặn LLM. Khi đang chờ, có thể chọn Hủy AI, sửa draft hoặc đổi chat; kết quả cũ không được áp vào draft/chat mới. Đóng phiên cũ rồi đăng nhập tài khoản khác giữ nội dung theo tài khoản mới. [Kết quả kiểm5 ca fixture trên ZIP](llm-composer-rc-2026-12-09.md).

![Giao diện AI trên User JAR](../ai-evidence/member1_24127014/full-rc-2026-12-09/live-ai.png)

Từ form reset nhập thông tin tài khoản/email đã đăng ký. Mật khẩu cũ A còn dùng được trước khi kích hoạt mật khẩu chờ B nhận qua email; B có hạn10 phút. Đăng nhập bằng B để kích hoạt; sau đó A bị từ chối và phiên cũ thu hồi. Người dùng đọc email riêng, không gửi nội dung hoặc mật khẩu vào issue/log. Lỗi gửi email không làm đổi A. Candidate đã có một lượt live RC46/inbox được xác nhận; việc dùng hướng dẫn không cho phép runner tự gửi lại email/thêm gọi Gemini.

## Admin xử lý spam

Đăng nhập bằng role Admin, chọn đúng report và tài khoản bị báo cáo trước khi khóa. Xác nhận khóa sẽ xử lý report, đổi trạng thái tài khoản và thu hồi session. Mở khóa cho phép đăng nhập phiên mới, không mở lại report đã processed hoặc khôi phục session cũ. Chọn Bỏ qua báo cáo để dismiss đúng report, không đụng report đang chờ khác.

![Admin sau unlock, report cũ giữ trạng thái đã xử lý](../ai-evidence/member1_24127014/full-rc-2026-12-09/spam-target-unlocked.png)

Các bảng Admin có filter/sort và thống kê theo contract; thử giá trị tên/khoảng ngày/năm đúng dữ liệu. Biểu đồ có12 tháng. Giá trị LT/EQ/GT là nhỏ hơn/bằng/lớn hơn; LE/GE giữ tương thích. [Checklist](final-v2-checklist.md) tách các thao tác UI đã kiểm với semantic API và biên chưa kiểm chéo; hướng dẫn này không thay xác nhận mọi control đã được thử trên artifact cuối.
