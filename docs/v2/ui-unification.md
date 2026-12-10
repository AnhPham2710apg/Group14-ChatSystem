# Đồng bộ User và Admin V2 theo thiết kế V1

## Phạm vi

Yêu cầu người dùng ngày07/12/2026: đưa User/Admin V2 về thiết kế V1, giữ các chức năng thật đã tích hợp. Nhánh `integration/v2-ui-unification-20261207` tách từ #184 (`0513cdc`); không lấy các thay đổi fault/G06 đang dở của nhánh khác, không sửa WIP main.

Tham chiếu: `main-chat.fxml`, `user-style.css`, `AdminWorkspace`, `admin-style.css`, các form tài khoản V1 và bộ token chung. Giữ teal #176b67, rail #0f4f4c, nền #f3f6f5, panel trắng và selection #e6f1ef; Segoe UI với cỡ/độ đậm theo vai trò. CSS mới có scope live để các mẫu V1 tiếp tục dùng làm đối chiếu.

## Thay đổi giao diện

- User dùng lại nav rail V1, avatar tài khoản thật, nút Nhóm/Đăng xuất bằng icon có tooltip và accessible text. Bỏ thanh identity thứ hai phía trên; profile save vẫn cập nhật tên thật qua avatar/tooltip.
- Chat có sidebar, avatar và unread thực, lọc danh sách đã tải và ba bộ lọc loại hội thoại. Không gọi phần lọc này là tìm trên toàn server. Lọc không đổi conversation/draft; phân trang API vẫn hoạt động.
- Tin gửi/nhận là bong bóng V1, người gửi nhóm lấy tên từ GROUPS.GET khi có quyền; thiếu tên thì giữ ID thật. Không chế timestamp/last-message/online/encryption state khi API không cung cấp.
- Header có tìm lịch sử và bật/tắt thông tin hội thoại. Panel thông tin dùng dữ liệu nhóm thật; hide/clear/report giữ handler cũ. Màn hình hẹp tự thu panel, vẫn mở lại được bằng nút thông tin.
- Composer giữ text/send/Enter, nonce và draft; chỉ hiện retry/discard khi có tin chờ. AI nằm trong vùng chat, giữ consent, xử lý kết quả muộn và guard E2EE. Các mã văn phong được hiển thị bằng nhãn tiếng Việt, giá trị protocol không đổi.
- Social/nhóm dùng cùng nền/card/avatar, action toolbar có thể xuống dòng. Mọi lời mời, block, quyền nhóm, remove/leave/role vẫn dùng service hiện tại.
- Admin dùng rail xanh đậm, trạng thái mục đang chọn, tiêu đề trang, filter card và bảng theo V1. Actions vẫn có đủ create/update/state/password/logins/friends; thêm tooltip giá trị đầy đủ ở ô bảng. Bộ lọc xuống dòng, cột co theo cửa sổ, nhãn trạng thái/sắp xếp được dịch ở lớp trình bày.
- Nhóm/spam/activity/chart trong Admin dùng cùng shell và tiêu đề. Login, editor và các dialog xác nhận dùng style chung; nhập liệu và payload tiếp tục đi qua backend V2.

## Ranh giới giữ lại

Không đổi server/DAO, protocol, migration, credential handling ở server hoặc luật quyền nhóm. Không đưa JDBC vào client. Không mở plaintext cho E2EE hay bỏ xác nhận gửi dữ liệu tới AI. Không thay dữ liệu thật bằng seed gallery.

Các ID control đang dùng bởi acceptance được giữ. Đổi vị trí identity được kiểm bằng avatar/tooltip thay vì assertion tìm thanh header đã bỏ. Test vẫn xác nhận tên từ DB và tên sau profile save; không bỏ kiểm identity để làm xanh.

## Kiểm tra và evidence

Lệnh tái lập bộ UI chung, trên PG16 riêng:

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check UiUnification -WithUi -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
```

`UiUnification` chạy AccountUi, DirectChatUi, GroupSendUi, M2Ui, M2WorkspaceUi, CompletionUi và DirectFailureUi cùng một DB thử. M2Ui mở ba stage riêng; thêm kiểm Admin filter/audit/friend stats/chart sau đổi shell. DirectChatUi kiểm local filter và panel toggle giữ conversation/draft. Provider/email trong các test vẫn là double; không chứng nhận live SMTP/Gemini.

Evidence tại `docs/ai-evidence/member1_24127014/ui-unification-2026-12-07/`.

Các lượt trung gian được giữ:

1. `regression.log`: backend Direct32/Group27/M2Network52 đạt; AccountUi dừng vì assertion còn tìm thanh identity cũ. Không ghi toàn lượt PASS.
2. `ui-regression.log`: compile check lỗi do harness M2 chuyển sang nhiều stage nhưng còn reference container cũ. Đã sửa reference, không thay logic application để né assertion.
3. `ui-final.log`: DirectUI37, GroupUI26, M2UI22, WorkspaceUI34, faultUI37 đạt trên bản trước các chỉnh nhãn/độ tương phản/dialog cuối. Không lấy lượt này thay kiểm source cuối.
4. `acceptance-final.log`: compile dừng do thiếu qualification `java.util.List`; đã sửa, không tính PASS.
5. `acceptance-confirmed.log`: AccountUi đến ca login bằng password mới còn assertion header cũ; đã chuyển sang tooltip thật như các ca identity khác.
6. `acceptance-complete.log`: Account54, DirectUI37, GroupUI26, M2UI22, WorkspaceUI34 và CompletionUI40 đạt assertion; có một NPE từ `Thread-1` không có stack đầy đủ trong phần Completion, sau đó faultUI timeout login `failureui.a`. **Toàn lượt exit1, không ghi full PASS.**
7. Đối chiếu `completion-baseline-184.log`: đúng source #184, CompletionUI40/exit0, không thấy NPE trong lượt này. `completion-isolated.log`: source UI mới, bật full stack và handler bắt exception luồng nền, CompletionUI40/exit0, không tái hiện NPE. Chưa xác định nguyên nhân NPE ở lượt gộp, không gọi là đã sửa hoặc chắc chắn có từ trước.
8. `fault-isolated.log`: harness3s vẫn timeout login sau pre-forward disconnect; không tính PASS. `fault-production-budget.log`: giữ nguyên timeout ứng dụng15s, đổi riêng harness sang đúng cấu hình đó và cố ý giữ phản hồi AUTH.LOGIN3,5s bằng relay. Kiểm pending form/không submit lặp, sau đó timeout SEND, retry/nonce/draft/account isolation đều đạt40/exit0. Đây là sửa giả định thời gian của test; không nhận đã xác định nguyên nhân độ trễ trước đây hoặc sửa production networking.
9. **`acceptance-release-source.log`: source bàn giao đạt exit0**: Jdbc23, AccountUi54, DirectUI37, GroupUI26, M2UI22, WorkspaceUI34, CompletionUI40, faultUI40 và ca LOGIN chậm có kiểm soát. Không có exception luồng nền trong log lượt này. CompletionUI giờ fail nếu default uncaught handler bắt lỗi nền; không dùng riêng chuỗi PASS để bỏ qua exception.
10. `release-build.log`: Maven release BUILD SUCCESS,127 source. `architecture-final.log`:5129 project edges + negative fixtures đạt. `artifacts.log`: cả ba role JAR/entrypoint/local dependencies/boundary đạt; kiểm thêm User/Admin JAR có ChoiceLabels và stylesheet mới. Hash tại JAR-SHA256SUMS.txt; không nhận đã chạy lại full packaged DB preflight của #184 chỉ từ artifact check này.

Ảnh kiểm tự động là render của các client thật với fixture và local AUTH/TLS/PG16, không phải nghiệm thu thao tác tay của thành viên. Ảnh GROUP từ cửa sổ OWNER có thể chứa tin khi thành viên khác vắng; assertion của thành viên vào lại kiểm riêng khoảng vắng bị ẩn.

## Giới hạn

Chưa phải full release acceptance, crypto integration hoặc review độc lập. Timeout fault UI đã tồn tại ở lượt #184; nếu kiểm UI hiện tại đạt cũng không có nghĩa đã xác định/sửa nguyên nhân lỗi gián đoạn đó. Không merge dev/main, đóng PR gốc hoặc đổi Project bằng kết quả đồng bộ thiết kế.

## Ảnh bản đồng bộ

[User DIRECT](../ai-evidence/member1_24127014/ui-unification-2026-12-07/direct-chat-user-b.png), [User GROUP](../ai-evidence/member1_24127014/ui-unification-2026-12-07/group-send-ui.png), [Admin users](../ai-evidence/member1_24127014/ui-unification-2026-12-07/admin-users-unified.png), [Admin chart](../ai-evidence/member1_24127014/ui-unification-2026-12-07/admin-chart-unified.png).

Đã mở ảnh để kiểm trực quan. Lượt đầu phát hiện header bảng nhạt và cột nhỏ, sau đó sửa contrast/width và chụp lại trên source mới. Đây là ảnh từ kiểm source UI; không gán thành ảnh JAR release hay thao tác tay.

Bộ kiểm cuối không xóa kết quả các lượt trước: NPE ở lượt gộp trung gian chưa xác định nguyên nhân; bản gốc và bản mới chạy Completion riêng đều đạt, lượt gộp cuối cũng không tái hiện. Điều này không phải cam kết đã sửa một lỗi JavaFX/network chưa được định vị.

## Bản mở cho người dùng kiểm trực tiếp

Đã mở User/Admin từ role JAR mới, nối server demo local18814 và PG16 demo riêng55474 đã tạo ở lượt xem trước. Runtime config client nằm trong `target/ui-review/{User,Admin}` (ignored), chỉ có host/port/truststore và cấu hình client; không chép DB credential hoặc khóa riêng server vào client config. Tài khoản thử `ui.anh`, `ui.minh`, `ui.admin`; mật khẩu fixture được cung cấp riêng trong chat. Đây là demo local để người dùng đối chiếu, không phải triển khai hoặc chứng nhận thao tác tay.
