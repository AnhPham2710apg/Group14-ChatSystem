# Prompt và phạm vi AI

Nguyên văn yêu cầu lượt thực hiện:
> Thực hiện kế hoạch luôn nhé, ưu tiên review lại #217 bản mới, kiểm tra #223 đã sửa chưa và ghép #220 vào #222. Task nào đủ điều kiện hoàn thành thì tick Done.

Codex đọc diff/review/checklist; chạy E2eeDevice59, mutation khóa cũ và R03 trên fixture PG16 riêng; kiểm package22; lưu evidence, hoàn tất phần ghép220 đã có local và cập nhật metadata được ủy quyền. Không sửa runtime217/223, không nhận test tự động là sinh viên nghiệm thu tay hoặc tự hiểu bài. Bản sửa217 do Minh bàn giao; package220 giữ nguồn Minh. Log followup-* và review-35c-* có sẵn từ lượt chuẩn bị trước, không nhận là chạy lại trong lượt này. DB invocation ban đầu truyền nhầm PostgresBin vào script R03 nên lỗi bind tham số; đã dùng wrapper tạo cluster và gọi đúng Psql/PgDump/PgRestore, giữ cả log lỗi.
