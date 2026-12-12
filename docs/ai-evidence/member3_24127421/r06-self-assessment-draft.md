# Bản nháp tự đánh giá cá nhân V2 — Bùi Nguyễn Đăng Khoa

**MSSV** 24127421 · **Phần việc** CSDL PostgreSQL, Admin, quyền nhóm, mã hóa nhóm, kiểm thử và hồ sơ bàn giao

Bản nội dung R06 cập nhật ngày 10/12/2026. Phần tự đánh giá do Codex hỗ trợ biên tập từ những nội dung Khoa đã xác nhận. Các minh chứng kỹ thuật đi kèm là nguồn để đọc lại sau khi hoàn thành V2. [Mẫu nhật ký AI](../../ai-logs/template-ai-log.md) · [R06 #137](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/137)

## 1. Kiến thức kỹ thuật đã tiếp thu

Qua việc đọc thay đổi trên PR và xem kết quả kiểm thử, em hiểu tổng quát hơn cách các phần việc V2 được triển khai và nhận ra kiến thức đã học được áp dụng ở đâu. Hiện em nắm các nội dung ở mức sơ bộ và cần ôn thêm để tự giải thích chi tiết một ví dụ kỹ thuật. Sau khi hoàn thành V2, em dự định dùng phần V2 trong thư mục ôn tập đồ án `On-tap-Project` và đối chiếu với phần V1 khi cần củng cố kiến thức nền.

| Chủ đề dự kiến đọc lại | Minh chứng để ôn tập |
|---|---|
| PostgreSQL 16, migration và khôi phục | Phần R03 đã có bộ kiểm cài sạch, nâng cấp dữ liệu V1, chạy lại migration, sao lưu và khôi phục. Ví dụ để trình bày là ledger giữ lần nâng cấp chạy lại an toàn và giao dịch hoàn tác khi một migration lỗi. [PR #168](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/168) |
| Quyền nhóm và lịch sử | G03 ghi đổi thành viên và ranh giới lịch sử trong cùng giao dịch. Bộ kiểm phân biệt rời nhóm với tham gia lại. Có thể giải thích nhóm giữ lịch sử ra sao và vì sao cần nhất quán thứ tự khóa với luồng gửi tin. [PR #165](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/165) |
| Mã hóa phía client | E02 có mã khóa thiết bị, bọc khóa và AES-GCM. E03 quản lý phiên bản khóa, E04 đọc tin theo đúng phiên bản. Có thể đối chiếu vì sao đổi thành viên cần thu hồi epoch cũ và vai trò khác nhau của TLS với mã hóa nội dung tin. [PR #173](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/173) · [Minh chứng M3](session-2026-12-03-v2-m3.md) |

## 2. Kỹ năng đã cải thiện

**Đọc và đối chiếu thay đổi trên PR với yêu cầu.** Trong quá trình xem lại các phần việc V2, em đã tự đọc mã và các thay đổi trên pull request, đối chiếu với yêu cầu của từng task và xem kết quả kiểm thử liên quan. Qua đó, em hiểu rõ hơn một yêu cầu được chuyển thành thay đổi trong mã nguồn như thế nào và kết quả kiểm thử giúp kiểm tra phần thay đổi đó ra sao. Em cũng nhận ra những kiến thức đã học được áp dụng ở đâu trong dự án, từ đó hiểu rõ hơn cách đưa lý thuyết vào một tính năng cụ thể.

**Sắp xếp công việc theo tiến độ và mức ưu tiên.** Em biết phân bổ thời gian trong ngày, chọn việc cần làm trước theo mức ưu tiên và tiến độ từng task. Em cũng biết điều chỉnh kế hoạch khi có việc cần chờ phần của thành viên khác.

**Sử dụng AI trong mức sử dụng hiện có.** Em biết phân bổ các lượt làm việc với AI theo các việc cần xử lý để giảm gián đoạn và tiết kiệm thời gian trao đổi.

**Minh chứng đối chiếu**

- Khoa đã chọn làm các task cùng hạn 05/12 trước và yêu cầu tách phần cá nhân đã kiểm xong khỏi phần còn phải ghép với thành viên khác. Có thể dùng PR #165 làm ví dụ về cách tổ chức review sớm trên nhánh nền tích hợp. [Minh chứng M2](session-2026-12-01-v2-m2.md)
- Trong lượt chuẩn bị G03, Codex đối chiếu trạng thái GitHub, kiểm đúng commit mới của từng PR nền và thử ghép M2 với bản xác thực đã sửa. Đây là dữ kiện để Khoa tự đối chiếu cách đọc diff, xác định phụ thuộc và kiểm lại đúng commit trước khi duyệt. [Minh chứng review ngày 04/12](session-2026-12-04-g03-review.md)
- Các lần chạy 43 ca E02, 33 ca E03 và 15 ca E04 do Codex thực hiện trên nhánh chuẩn bị. Kiểm gửi nhóm thật được bổ sung sau đó trên bản tích hợp. [Minh chứng M3](session-2026-12-03-v2-m3.md)
- Ngày 08/12, Codex hỗ trợ ghép API khóa vào giao diện #223, kiểm chương trình trên PostgreSQL/TLS và gửi review dựa trên commit cụ thể. Khoa có thể dùng phần này để tự đối chiếu cách phân biệt kiểm ở lớp API, kiểm giao diện nhiều cửa sổ và kiểm bản đóng gói. Cần diễn đạt bằng trải nghiệm thật của mình khi nộp. [Minh chứng tối 08/12](session-2026-12-08-khoa-code-sprint.md)

- Ngày 10/12, Codex thực hiện nghiệm thu độc lập R03/#203 và ca ba UserApp trên ZIP chính thức, kiểm lại các bản vá và gửi Approve #222. Đây là bằng chứng kỹ thuật để đối chiếu với yêu cầu, cùng phần tự đọc và đối chiếu của Khoa nêu ở trên. [Review #222](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6278026433)

## 3. Thời gian tiết kiệm được và cách sử dụng

Việc sắp xếp các lượt trao đổi với AI giúp em tiết kiệm thời gian làm việc và giữ tiến độ trong ngày. Em chưa định lượng số giờ tiết kiệm. Phần ôn tập để tự giải thích chi tiết các ví dụ kỹ thuật là kế hoạch sau khi hoàn thành V2.

## Nguồn hồ sơ

Các PR, commit và nhật ký được liệt kê tại [danh mục R06](../../v2/khoa-r06-prep.md). Phần tự đánh giá cá nhân cũng được tóm tắt ở README mục 4.3 và trong nhật ký AI của Khoa.
