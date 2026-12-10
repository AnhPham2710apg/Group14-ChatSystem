<!-- CURRENT-ANH-SCOPE-20261209 -->
> Ưu tiên code theo chỉ đạo mới: #131 Done theo scope composer, #133/#135/#202/#205 In Review; #136/báo cáo/video/tự đánh giá/slide để sau, không chặn task code. Anh7 Done/18 In Review/2 In progress. [Tiêu chí Done L03](anh-scope-done-2026-12-09.md) · [Native psql và kiểm lỗi SMTP từ JAR](native-psql-acceptance-2026-12-09.md). Không đóng cha/E04/RC tổng hoặc nhận hồ sơ đã xong; số cũ bên dưới giữ lịch sử.
<!-- /CURRENT-ANH-SCOPE-20261209 -->
# LLM composer: callback chậm từ ZIP RC — 09/12/2026

Tiếp tục #131/#133/#135/#205 sau bàn giao1eaef76. **135 assertions PASS,5 ca âm có kiểm soát**, không sửa application code hoặc build lại role ZIP. Chỉ gọi provider/mailer fixture:7 generation (1 lỗi chủ động) và1 reset submission giả; không gọi Gemini/SMTP thật. Bộ fixture mặc định kiểm lại **46 PASS**, vẫn2 generation và1 reset giả. Bốn tổ hợp stale+live bị chặn trước setup; CI chỉ compile helpers và guard, không chạy desktop/live.

## Expected/actual

| Ca | Thao tác khi provider đang giữ phản hồi | Actual |
|---|---|---|
| Draft edit | Gửi rewrite có consent, sửa draft mới trước khi thả | Future thật thành công; draft mới giữ nguyên, result ẩn/rỗng, Apply disabled |
| Đổi chat | Chọn hội thoại DIRECT thật khác, soạn draft mới rồi thả | Phản hồi chat cũ không áp vào chat mới; draft mới giữ nguyên, không có result/Apply |
| Hủy AI | Bấm Hủy AI khi generation pending, rồi thả | Giữ draft, result ẩn/rỗng, Apply disabled dù response thành công |
| Provider lỗi | Giữ generation rồi thả với DEPENDENCY_UNAVAILABLE giả | Future lỗi đúng kỳ vọng, UI có trạng thái lỗi, giữ draft, không Apply |
| Đóng phiên UI | UserApp.stop/start, đăng nhập peer khác trước khi thả | Transport cũ đóng/future lỗi; draft tài khoản mới giữ nguyên, composer cũ không dùng được |

Sau cả5 ca, cuộc trò chuyện gốc giữ nguyên số tin fixture; không dùng assertion này để suy số tin toàn bộ DB. Positive rewrite/suggest, consent/cancel, chỉ Apply mới chép draft và reset activation/revoke/pending0 tiếp tục đạt trong cùng lượt135. Assertions gồm cả wait/role checks, không cộng thành135 chức năng.

Một User JVM và một Server JVM từ đúng role JAR/lib; ca cuối mở lại đối tượng UserApp trong cùng JVM, **không** gọi là kill/reopen process hoặc nhiều UserApp JVM đồng thời. Các kiểm nhiều UserApp E2EE JVM vẫn thuộc [lượt RC trước](full-rc-progress-2026-12-09.md).

## Đồng bộ phản hồi

Provider fixture có gate ARM/RELEASE, chỉ mở trong chế độ `fixture-stale`. UserApp dùng public Connector và production ClientTransport.connect. Helper chỉ đọc bảng pending qua reflection để giữ future của request thật; không thay field/future, không giả response ở client. Sau future hoàn tất, gửi SYSTEM.PING trên cùng transport, rồi chờ JavaFX queue fence: response trước đã được reader xử lý và callback đã qua hàng đợi trước assertion. Không dùng sleep đoán lúc callback đến. Ca stop/start kiểm connection retirement và UI account mới; không nhận là late response được đọc lại trên socket đã đóng.

Gate chỉ giữ dưới30s; không tăng timeout production. Tôn trọng cooldown10s giữa các generation của cùng actor. Default fixture/live vẫn đòi đúng2 generation và1 mail; flag mới bị từ chối khi thiếu fixture hoặc bật live, trước khi đọc config/secret/DB. Không lặp live sau khi sửa helper.

## Artifact và tái lập

User ZIP f305ee8b942e845097cbc47cd4365269ad1af86afba5f8711bd627ea8eaa8d1e; User JAR d5e61c639c21876c4b7d5511da17b41fb52f917c38935027741eddb20c01581c. Server ZIP598b0a39df71f0cfa4829de658ca3bda5b8536b02cd3e4b24a853c0f368c92ae; Server JAR934aae85c327fac41e3487758f30bcb24be2892f267d1053ed317f805b5b8d61. Hash trước/sau đều giữ nguyên, trùng bộ full RC09/12.

```powershell
./scripts/verify-rc-services-standalone.ps1 -PostgresBin '<PG16>/bin' -UserZip '<User ZIP>' -ServerZip '<Server ZIP>' -UseFixtureProviders -CheckStaleCallbacks -RuntimeRef 1eaef766afe47c509f1cb60568e28edb6c2233c3
```

Bỏ `-CheckStaleCallbacks` để chạy lại fixture mặc định46. Không dùng AllowLiveServices cho ca chậm/lỗi. JDK21/Windows/JavaFX từ role ZIP, DB fixture mới và migration001–007; sau chạy process/cluster dừng và file password tạm bỏ. Không đưa DB dump/config/private pipe vào Git.

[Raw logs, ảnh, PID, source blobs và manifest](../ai-evidence/member1_24127014/llm-composer-rc-2026-12-09/). Log User ghi providerMode=fixture; wrapper xác định mode=fixture-stale, stale-result ghi chính xác7 generations/5 scenarios. Ảnh được kiểm trực tiếp trước khi bàn giao.

![Tài khoản mới giữ draft sau khi thả generation cũ](../ai-evidence/member1_24127014/llm-composer-rc-2026-12-09/fixture-stale-new-account.png)

## Review và trạng thái tại lượt b6a9bd5 (lịch sử)

LlmComposer/LlmClient/UserApp/AccountClient/ClientTransport có blob không đổi giữa Khoa COMMENTED a6a9642 (CompletionUi46) và candidate1eaef76; file blobs lưu riêng. UserWorkspace có thêm connectKeys trong đường nhóm; LiveDirectPane tích hợp crypto đã thay đổi, không suy review toàn bộ delta mới từ review source cũ. E2EE pair RC trước kiểm AI entry disabled khi có encrypted DTO thật; không chia sẻ plaintext với provider trong nhóm mã hóa.

#131 đủ bằng chứng chức năng để bàn giao **In Review**, chưa Done: vẫn cần reviewer khác tác giả chốt scope/phụ thuộc E04 và các delta tích hợp. #133 cập nhật matrix/evidence; #135/#202/#205 còn reviewer/kiểm chéo tổng; #136 có thêm hướng dẫn bảo vệ draft nhưng chờ nhóm chốt hồ sơ. Không tự approve222 hoặc merge dev/main. Đóng góp/video/tự đánh giá do sinh viên xác nhận.

Manifest154 của full-RC cũ được hiểu tại155141a, không phải hash helpers mới của lượt này. Manifest mới trong thư mục evidence ở trên ghi riêng blob staged của helpers/CI và evidence lượt này, loại chính nó; giữ nguyên kết quả/hash/phạm vi của các lượt trước.
