# DIRECT thật và điểm nối C07 — 05/12/2026

## Phạm vi source

Nhánh riêng `integration/v2-live-direct-c07-20261205` từ preflight5d59684 (#179). Lấy chọn lọc7 file DAO/handler/service chat từ C06 `34ebec73a72c3efeded297b0bdbdee42f0ed21e5` (kế thừa C01 head11bd85b và C02 ebdac421). Không merge toàn bộ chuỗi PR chat hoặc thay ServerMain bằng bản cũ. #149 vẫn CHANGES_REQUESTED, #153 chưa có reviewDecision; nhánh này là đề xuất tích hợp để review, không duyệt thay tác giả/reviewer. #176 đã được Khoa approve tại6388c3a.

## Thay đổi thực tế

- Factory dispatcher production cài thêm ConversationHandlers/MessageHandlers, giữ account/reset/Admin/social/LLM hiện có.
- Handler lấy snapshot userId/authVersion nguyên tử từ ClientConnection; detach trước khi lấy proof trả UNAUTHENTICATED thay vì NPE. Service kiểm proof trong transaction. Open/send khóa cặp user theo ID; list/history/search/ACK/hide/clear kiểm actor dưới khóa cùng connection. Retry đã commit vẫn kiểm proof trước trả duplicate.
- Giữ quy tắc C01: A mở trống chỉ A thành participant; B thấy sau tin đầu commit hoặc B chủ động mở. CLEAR/HIDE không xóa participant. Không chạy probe phiên cũ; nhận xét authVersion là kiểm tĩnh và sửa contract, không phải tuyên bố tái hiện exploit.
- ChatClient là adapter typed dùng cùng AccountClient của phiên đăng nhập. UserApp cài LiveDirectPane và callback social thật, không còn truyền null hoặc dùng ID preview cho chat authenticated. Gallery V1 riêng vẫn giữ preview.
- Có danh sách hội thoại/phân trang, history/tin cũ, SEND và event realtime, ACK giao/đọc khi hiển thị/có focus, search/AROUND, hide và clear phía mình có xác nhận. Search toàn bộ chỉ mở kết quả khi hội thoại đã được tải vào danh sách; có thể tải thêm hội thoại trước.
- Bản nháp và pending nonce được giữ theo account/conversation trong bộ nhớ ứng dụng. Mất kết nối yêu cầu đăng nhập lại; retry thủ công giữ clientMessageId để chống gửi trùng. Thành công chỉ xóa draft nếu vẫn bằng nội dung vừa gửi. Bỏ lần gửi cần xác nhận vì server có thể đã lưu.
- Callback có revision/selection guard; cập nhật danh sách không tự đổi hội thoại đang chọn. Rời view/đổi chat/logout đóng confirmation và hủy LLM consent. Nhóm chưa hỗ trợ ở pane này: chọn GROUP xóa selection DIRECT cũ, khóa gửi/AI; không gửi nhầm sang người trước. LLM chỉ nhận ID thật của DIRECT đã mở; server vẫn kiểm quyền/E2EE độc lập.

## Kiểm tự động và sự cố đã ghi

Backend `DirectChatCheck` dùng AUTH.LOGIN, TLS, PG16, dispatcher production và typed adapter thật; mail/provider là double không được gọi. Lượt đầu PASS32: visibility DIRECT, first event, idempotent retry/concurrent retry/relogin, keyset, history/search/around, hide/clear, outsider/spoof rejection, block/unblock và offline catch-up. Không lấy legacy check dùng LOGIN giả làm bằng chứng tích hợp.

UI `DirectChatUiCheck` chạy hai UserApp window trong cùng JVM, đăng nhập thật, bấm Chat từ social, gửi/nhận, search/around/hide, giữ draft, block/retry, logout/late event. Lượt cuối PASS34, gồm event ở hội thoại khác không đổi selection/draft và GROUP fixture khóa DIRECT cũ. Fixture GROUP chỉ kiểm UI guard, không chứng nhận backend group.

Hồi quy `AccountUiCheck` PASS52 sau khi giữ cả draft chưa chọn hội thoại (key0, không tự gửi hoặc chuyển sang người khác). Bộ này kiểm account UI/profile/password và reauthentication/logout; dispatcher của bộ này chỉ cài các handler account, nên không lấy PASS52 làm bằng chứng chat. Bản cuối đã build lại sau sửa draft này. ArchitectureCheck trước sửa draft đạt4153 edges cùng negative fixtures; ReleaseArtifactCheck đạt3 role JAR/entrypoint/manifest/boundary. CI sẽ kiểm lại source cuối.

Các lượt không sạch:

1. Lượt UI31 đầu báo PASS nhưng log shutdown còn NPE khi ClientConnection detach. Không tính đó là lượt sạch; đã thêm snapshot proof rồi chạy lại.
2. Lệnh clean/package khởi chạy khi UI còn dùng target, Maven từ chối xóa file PostgreSQL đang khóa. Đã chờ UI/PG dừng, chạy lại tuần tự. Lượt UI cuối sau sửa guard đạt34, không có ERROR/Exception trong log.
3. Lệnh Maven gộp dependency-copy với excludeGroupIds=org.openjfx làm release thiếu JavaFX. jdeps phát hiện và dừng preflight; đã build lại riêng `-Prelease -Djavafx.platform=win package`. Đây là lỗi lệnh kiểm/đóng gói, không ghi thành PASS của ZIP thiếu dependency.

Maven verify/package không có test trong src/test: các runner trên chạy riêng. Ảnh là kiểm tự động do trợ lý, không gán thành thao tác tay/đóng góp của Minh hoặc Anh.

## Tái lập

```powershell
mvn --batch-mode --no-transfer-progress verify dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check DirectChat
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check DirectChat -WithUi -UiOnly -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
# Chờ runner và PostgreSQL kết thúc trước clean/package; không gộp cờ exclude JavaFX vào release.
./scripts/verify-release-preflight.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -MavenCommand 'C:/path/to/mvn.cmd'
```

Preflight mới biên dịch ReleaseDirectCheck chỉ bằng User.jar/lib đã giải nén, chạy sender/peer trong hai JVM riêng và Server.jar riêng: đăng nhập, peer readiness, event hai chiều, history và retry cùng nonce. Đây là bằng chứng tách biệt với hai cửa sổ UI cùng JVM; chưa thay nghiệm thu hai–ba cửa sổ JAR tương tác đầy đủ.

## Kết quả đóng gói source cuối

Maven release BUILD SUCCESS; wrapper cuối exit0 sau khi PostgreSQL đã dừng. Evidence local `dist/preflight-65579894ca7647d2ab4b5bf50fab7efb`; dùng `-SkipBuild` với JAR từ lần build source cuối ngay trước đó, không đổi main code giữa build và kiểm. [Log cuối](../ai-evidence/member1_24127014/live-direct-2026-12-05/packaged-final.log), [SHA256 cuối](../ai-evidence/member1_24127014/live-direct-2026-12-05/SHA256SUMS-final.txt).

| Kiểm | Kết quả |
|---|---|
| Role JAR/manifest/jdeps, client không có server classes/private key/DB config | PASS |
| R03 fresh/demo/V1 upgrade/rollback/retry, ledger001–004 | PASS |
| Packaged account API | PASS12; TLS ping2 |
| DIRECT hai client JVM độc lập, Server.jar thật | Sender6 + peer3 PASS |
| Packaged User/Admin login/social/table UI và executable startup smoke | User5 + Admin3 PASS; smoke5s mỗi entrypoint |
| V2 backup/restore, fingerprint gồm conversations/message_hidden, rerun | PASS |
| Đổi DB/port ngoài JAR, kiểm lại profile/friendship và hash | Restored3 + ping2 PASS; hash3 JAR không đổi |

Các file có hậu tố initial phản ánh preflight đã đạt trước sửa draft chưa chọn hội thoại; chỉ SHA256-final dùng cho ZIP source cuối. Hai ảnh DIRECT đã mở kiểm trực quan là của runner UI34; không phải ảnh full RC.

## Còn chờ

Review độc lập đúng head; test đầy đủ retry sau mất response/mạng thật, UI resize/bàn phím do thành viên xác nhận và các ca race của #118. Không tự hoàn tất C01/C02/C03/C07/C08 hoặc đổi review #149. Nhóm/G05/G06/E01–E04, live SMTP/Gemini và full RC vẫn chưa nghiệm thu. Tự động reconnect/session reauthentication và lưu draft qua restart ứng dụng chưa triển khai; hiện đăng nhập lại và retry thủ công, draft chỉ trong cùng tiến trình. Không merge dev/main.

[Kế hoạch đã đối chiếu](repo-review-plan-2026-12-05.md), [evidence](../ai-evidence/member1_24127014/live-direct-2026-12-05/), [preflight trước khi ghép chat](release-preflight.md).
