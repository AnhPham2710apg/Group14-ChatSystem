# Nội dung họp chốt DB V1 — 15/11/2026

## Kết quả rà soát

Baseline source kiểm tra: `8459a08`, nhánh local fix/v1-control-outlines. DDL/seed không thay đổi so với dev `53affb1`; DB tích hợp #68 đã merge tại `d5a6bbb`. Khoa và Minh đều APPROVED head `5780ac0` của #68 sau lần sửa request. Review đã có không tự thay kết luận nghiệm thu gói nộp.

- DDL có 12 bảng public; đủ 12 mục tương ứng trong dictionary và các entity ERD; không còn bảng stub.
- Rà các nhóm quyết định đã ghi: định danh/xóa mềm; OWNER/kế nhiệm/đóng nhóm; bạn bè/block; spam theo chu kỳ mở khóa; thống kê; conversation/participant/cursor/history. Không đề nghị mở lại quyết định nhóm đã xác nhận.
- Export `git archive` từ 8459a08, giải nén vào thư mục mới và chạy runner PostgreSQL 16.16 từ chính bản giải nén: schema/seed thành công, PASS 76 assertions và 3 ca hai kết nối (OWNER race, DIRECT duplicate, close vs membership). Cluster thử đã dừng, không dùng DB làm việc.
- Evidence local: `../temp/v1-db-meeting-handoff.log` tính từ repo; archive là bộ source kiểm tra, chưa phải ZIP nộp có báo cáo/evidence Git.
- Sửa tài liệu local: bỏ trạng thái “chờ merge” ở tài liệu DB/quyết định; ERD đổi quan hệ USERS–LOGINS sang optional user vì logins.user_id nullable. Không sửa schema hoặc seed trong lần rà này.

Trong phạm vi các kiểm tra và rà soát này, chưa phát hiện lỗi chặn chốt thiết kế DB V1. Không tuyên bố đã chứng minh toàn bộ nghiệp vụ, phân quyền hoặc cạnh tranh của V2.

## Các lựa chọn đã được Anh xác nhận

| Điểm | Khuyến nghị | Lựa chọn khác và hệ quả |
|---|---|---|
| Cách dựng DB V1 | Chạy trên PostgreSQL 16, database mới rỗng, theo 01 → 02 | Script idempotent/migration cho DB cũ cần thiết kế và test thêm; không cần để nộp V1 |
| Bộ file chính thức | DDL và seed trong script/ là bản chính; draft chỉ truy nguồn | Chạy từng draft A/B/C dễ tạo schema trùng/không khớp bản tích hợp |
| Dữ liệu minh họa | Giữ seed hiện tại, ghi rõ fixture và credential demo | Chỉ thêm seed khi nhóm cần một hình minh họa cụ thể; không phải thêm chức năng. Một số trạng thái seed dựng lịch sử trực tiếp, không phải transcript chạy service |
| Phạm vi nghiệm thu | Chốt thiết kế/SQL V1; liệt kê phần service V2 trong báo cáo | Bắt buộc nối UI–DB hoặc làm API/send/join trước chốt sẽ mở rộng phạm vi và trì hoãn báo cáo |
| Đóng băng | Chốt đúng nội dung DDL/seed hiện tại, chỉ sửa lỗi đã tái hiện; gắn SHA release cuối sau review/merge | Tiếp tục thay schema khi viết báo cáo sẽ phải cập nhật ERD, seed, kiểm tra và ảnh liên quan |

## Nội dung họp đề xuất ban đầu

“Nhóm chọn PostgreSQL 16 và bộ 01_create_database_postgres.sql + 02_dummy_data_postgres.sql hiện tại làm DB V1. Triển khai trên DB rỗng, không chạy thêm draft. Giữ các quyết định nghiệp vụ đã thống nhất ngày 15/11. Chấp nhận kết quả review #68 và lần kiểm chứng từ source giải nén; hoàn thiện ERD/dictionary/báo cáo theo cùng schema. Các kiểm tra phân quyền/API/JDBC/send/join thực tế tiếp tục ở V2. Chỉ mở lại DB V1 khi có lỗi tái hiện.”

## Xác nhận chốt DB V1

Anh xác nhận trực tiếp trong hội thoại ngày 15/11/2026:

> Đồng ý dùng bộ schema/seed hiện tại làm DB V1 trên PostgreSQL 16; giữ các quyết định nghiệp vụ đã thống nhất. Chấp nhận kết quả review và kiểm chứng source sạch, hoàn thiện báo cáo theo cùng schema. Chỉ sửa DB V1 khi phát hiện lỗi cụ thể.

Phương án DB V1 đã được chủ repo chấp nhận. Bản DDL/seed được chốt là nội dung tại commit `8459a08`, giống dev `53affb1`; commit tài liệu `7db88a0` chỉ bổ sung kết quả rà soát, không sửa SQL. Đây là xác nhận do Anh cung cấp trong cuộc họp, không giả là chữ ký/comment riêng của Minh hoặc Khoa. Không thay quyền cho phép merge PR tài liệu/UI hoặc việc chốt ZIP/tag nộp cuối.

Từ đây chỉ mở lại DDL/seed V1 khi có lỗi cụ thể; nếu sửa phải ghi ca tái hiện, review và cập nhật evidence cùng phần báo cáo liên quan.

## Phân công đề xuất để chuyển sang báo cáo

- Anh: tập hợp evidence theo commit, hướng dẫn chạy và sửa trạng thái tài liệu; chuẩn bị PR tài liệu để review, hỏi chủ repo trước merge.
- Khoa: rà phần B, cardinality và nội dung ERD/dictionary dùng trong báo cáo; xác nhận evidence #52 đã đủ hay chỉ rõ ca thiếu.
- Minh: rà phần C, mốc lịch sử/cursor và phần giới hạn V2 trong báo cáo; xác nhận evidence #52 đã đủ hay chỉ rõ ca thiếu.
- Sau xác nhận nhóm: cập nhật #20/#50/#51/#52 theo phạm vi thực tế, chọn SHA/tag nộp cùng source cuối. Không tự Done các task báo cáo/ZIP từ kết quả DB.
