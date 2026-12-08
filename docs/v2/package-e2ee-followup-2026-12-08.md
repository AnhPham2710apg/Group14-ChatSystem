# Review217, hiện trạng223 và ghép220 — 08/12/2026

## Kết quả

- #217 exact head `e3b6a79301301417748282088aff8ff1598aca8e`: review diff từ a7c4220, chỉ đổi MINE reader locks và thêm regression. MINE giữ users FOR SHARE rồi group FOR SHARE; PREPARE/PUBLISH/membership/revoke writers giữ khóa ghi. FOR SHARE tương thích FK FOR KEY SHARE, vẫn chặn update/delete actor, auth_version và membership trong transaction. Không nới quyền snapshot/history/revoked.
- Chạy mới E2eeDevice59 + JdbcFoundation23 PASS trên source head này, TLS/PG16 thật. Regression barrier giữ PREPARE trước snapshot insert rồi cho MINE chen vào; cả hai hoàn tất, chỉ trả epoch được cấp trước khi rời, không trả epoch lúc vắng.
- Mutation độc lập dưới target: thay riêng MINE true→false (khóa ghi cũ), giữ test gốc; FAIL đúng Concurrent MINE/PREPARE SQLSTATE40P01. Source tracked không thay. Đây là service/DAO concurrency fixture, không nhận ca barrier là hai RPC qua TLS.
- R03 trên cluster riêng: fresh/demo/rerun/populated refusal, V1 backup/restore, upgrade001–007, rollback/retry và bảo toàn V1 PASS. Lệnh sai tham số đầu tiên chưa chạy DB, giữ log; wrapper sau gọi đúng tham số và đạt.
- Các log followup-e3 E03/G06/GroupSend đã có local từ lượt chuẩn bị; không nhận chúng là test mới của lượt này.
- #223 vẫn `65825ed`, chưa có commit sửa creator-left/reopen/same-device. Giữ CHANGES_REQUESTED theo finding đã commit ở2bebfbe; không chạy lại source không đổi, không ghép UI lỗi vào222.
- #220 `35c4d4a` đã được approve đúng head. Merge local `ff18acb` giữ parent gốc35c4d4a; regression `e960c87` kiểm unknown store và junction mang cả hai tên allowlist. Lượt này PackageInventory22 PASS mới. Full build/compile128/preflight trên e960c87 đã có log followup chuẩn bị (finished22:59), không chạy lặp lại: packaged API/DIRECT/PairUI/M2/GROUP/User/Admin và DB001–005/restore/external config đạt, chưa phải E2EE RC006–007.

## Task và giới hạn

#189/#190 đủ phạm vi task con: source207/1f0b14f, Minh APPROVED đúng head; Khoa đã chạy AdminFinal74 trên integration a6a9642, gồm fullName/null-user/rename/paging và LT/EQ/GT/GE/LE. Contract bổ sung đúng payload/fullName và audit policy trong lượt hoàn tất này. Số148 CI cũ là tổng bị cộng lặp; không gọi148 là scenarios độc lập. Có thể tick3 điều kiện bàn giao áp dụng, ghi điều kiện blocker không áp dụng, đóng task con; không đóng parent106/107/109.

#196 có API envelope qua TLS/PG16, permission/rejoin/revocation, migration fresh/upgrade/rerun trên exact e3b6a79, CI4/4 và review độc lập mới. Đủ task CODE-09 sau approval; không đóng parent125 hoặc nhận UI/full crypto RC hoàn tất.

#193 giữ In Review: Khoa có comment kiểm social/group nhưng chưa có kết luận formal approval rõ phạm vi selection/cancel/account/revoke của task. #194 giữ In Review: Gemini live UI còn503 ở evidence trước, không nhận provider fixture thay live success. #188 contract còn cần chốt integration crypto; #202/#204/#205/#133/#135 vẫn mở vì thiếu223, final crypto integration và RC thật.

Không tự approve222 hoặc merge dev/main. Sau push cần Khoa re-review package delta222; reviewer phải khác tác giả thực tế theo CONTRIBUTING. Dùng223 thay214 khi bản sửa đạt. Không làm thay đổi ngoại lệ rejoin đã chốt, fallback plaintext hoặc tự tin fingerprint server.

## Tái lập

- JDK21.0.12, PostgreSQL16.16 portable, source217/e3b6a79.
- scripts/verify-jdbc.ps1 -PostgresBin <pg16-bin> -Check E2eeDevice
- verify-mutation.ps1 -PostgresBin <pg16-bin> -Check E2eeDevice: expected exit1/40P01; script chỉ thay source trong target.
- execution-db-runner.ps1 -PostgresBin <pg16-bin> -Check JdbcFoundation: tạo cluster riêng, gọi verify-v2-release-db với Psql/PgDump/PgRestore.
- scripts/checks/PackageInventoryCheck.ps1 trên222/e960c87:22 PASS.

Evidence: [logs/prompt/runner/hash](../ai-evidence/member1_24127014/package-e2ee-followup-2026-12-08/). Không gọi SMTP/Gemini thật trong lượt này. Full RC và xác nhận sinh viên đọc hiểu/nghiệm thu tay còn riêng.
