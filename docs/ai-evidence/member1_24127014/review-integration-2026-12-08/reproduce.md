# Tái hiện findings trên source PR không sửa production

Các script Python là bản đã dùng trong lượt review. Chúng sao chép fixture có sẵn của tác giả PR rồi đổi/thêm expectation; không nhận fixture đó là đóng góp viết mới của người review. Source production và Git working tree của PR gốc giữ nguyên. Mọi file tạo thêm nằm dưới target bị ignore.

Yêu cầu Windows/JDK21/PostgreSQL16 và dependency Maven của checkout tương ứng. Chạy `mvn -B -P release package dependency:copy-dependencies -DoutputDirectory=target/dependency`, `scripts\compile.bat` ở checkout trước. PostgreSQL demo đang dùng không bị truy cập: verify-jdbc tạo DB/port riêng, dừng trong finally.

## #217 / head353a87aba48566b3505f09538aac15ee1abde54e

1. Tạo checkout đúng head trên, kiểm `git rev-parse HEAD`.
2. Đứng ở root checkout, chạy `py <thư-mục-evidence>/pr-217/prepare-review-cases.py`.
3. Chạy `./target/review-rejoin.ps1 -PostgresBin <PG16-bin> -Check E2eeDevice`.
4. Kết quả quan sát: `previously authorized epoch=3; returned=[]`, FAIL assertion policy rejoin. Baseline không đổi expectation đạt56. Hai kết quả không được gọi là cùng một suite đã pass.

Ca giữ các ràng buộc membership/snapshot/device trong fixture. C từng được cấp epoch3, device chưa revoke, remove/add lại rồi gọi MINE. Chỉ sửa assertion mong đợi theo policy user: phải còn envelope epoch từng có quyền, không phải mọi epoch trước khi mới vào nhóm.

## #218 / head9574e86f9672854ca7835df76ce8030d1bf5029b

1. Tạo checkout đúng head trên, kiểm SHA.
2. Đứng ở root checkout, chạy `py <thư-mục-evidence>/pr-218/prepare-review-cases.py`.
3. Chạy `./target/review-mode-retry.ps1 -PostgresBin <PG16-bin> -Check E2eeSend`.
4. Kết quả quan sát: FAIL retry đã commit sau setEncryption(false), RemoteError từ guard CONFLICT “Nhóm này chỉ nhận tin thường”. Baseline gốc đạt41.

Ca bổ sung dùng chính UUID/frame/version/device của tin đã commit, actor vẫn là thành viên và sender device chưa revoke. Không giả lập làm rơi ACK; nó cô lập phần retry sau commit/đổi mode để tìm vị trí guard sai. Không gọi SMTP/Gemini. Log giữ cả thông báo timeout socket fixture không dùng và nguyên nhân assertion/RemoteError chính, không suy mọi dòng log là cùng một lỗi.
