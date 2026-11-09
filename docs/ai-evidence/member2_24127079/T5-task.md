# T5: Script đóng gói ZIP V1 (#30) và khung báo cáo V1 (#27)

> Spec tự đủ cho worker. Worker trong worktree mới không thấy file chưa commit.

## Bối cảnh
- **Thư mục làm việc bắt buộc: `C:\Users\Minh\Desktop\chatServer-t5`** (git worktree riêng, đã ở nhánh `feature/v1-packaging` tạo từ `origin/dev`). Việc đầu tiên: `cd` vào đó, chạy mọi lệnh ở đó. **Không đọc/sửa/commit gì trong `C:\Users\Minh\Desktop\chatServer`** và các thư mục `chatServer-t*` khác. **Không push.** Không commit file `T5-spec.md`.
- Repo: Chat System Nhóm 14 (3 người: Phạm Nhựt Anh 24127014 = A, Nguyễn Tiến Minh 24127079 = C, Bùi Nguyễn Đăng Khoa 24127421 = B). Đọc `gh issue view 27`, `gh issue view 30`, `gh issue view 28` để biết yêu cầu.
- Đề, nộp phiên bản 1 (20%), hạn 23:00 22/11/2026. Tập tin nén gồm:
  - Thư mục `src`: mã nguồn các màn hình của 2 phân hệ.
  - Thư mục `script`: script tạo cơ sở dữ liệu.
  - Thư mục `git`: hình ảnh các commit của từng thành viên.
  - Tập tin báo cáo gồm: thông tin nhóm; danh sách công việc từng thành viên; bảng đóng góp từng thành viên (tổng 100); thiết kế cơ sở dữ liệu; danh sách các màn hình đã thiết kế (có hình chụp).
  - Cấu trúc tập tin nén sai hoặc báo cáo thiếu nội dung = 0 điểm. Thành viên không có commit = 0 điểm.
- Giảng viên yêu cầu thêm: file `README.md` (khai báo dùng AI) phải nằm ở **gốc** file zip; thiếu README bị coi là không khai báo AI.
- Phân công báo cáo (#27, theo `docs/TEAM-ROLES-V1.md`): A viết thông tin nhóm, bảng việc theo commit, mô tả/ảnh màn hình A; B viết ERD/data dictionary, mô tả/ảnh màn hình B; C (Minh) dựng **khung** báo cáo, ghép danh sách màn hình và ảnh, viết phần C. Ma trận màn hình và tên ảnh: `docs/v1/screen-matrix.md`; ảnh A ở `docs/v1/screenshots/anh/`, ảnh B ở `docs/v1/screenshots/khoa-admin/` (và các thư mục ảnh khác nếu có, kiểm tra bằng `git ls-files '*.png'`), ảnh C ở `docs/screenshots/user/`.
- Quy định AI của môn **cấm AI viết toàn bộ báo cáo**. Khung báo cáo chỉ gồm tiêu đề, bảng trống/có dữ kiện khách quan (tên màn hình, đường dẫn ảnh, file nguồn) và chỗ trống ghi rõ ai viết. **Không** viết đoạn văn mô tả, đánh giá hay tỷ lệ đóng góp thay thành viên.

## Mục tiêu

### Phần 1: `scripts/package-v1.ps1` (#30)
PowerShell 5.1 (Windows), không cài thêm gì. Tham số: `-OutDir` (mặc định `dist`), `-ZipName` (mặc định `Group14-V1.zip`), `-Report` (đường dẫn file báo cáo .pdf/.docx, bắt buộc khi đóng gói thật), `-GitImages` (mặc định `docs/v1/git-commits`), switch `-DryRun` (chỉ kiểm tra và in danh sách, không tạo zip).
- Thư mục tạm: `src/` lấy **chỉ file đang được git theo dõi** (`git ls-files src`), không lấy `bin/`, `target/`, file IDE. `script/` lấy `git ls-files script`. `git/` lấy ảnh từ `-GitImages` (giữ cấu trúc thư mục con theo thành viên). File báo cáo đặt ở gốc. `README.md` ở gốc.
- Kiểm tra và **thoát mã khác 0** kèm thông báo rõ nếu: thiếu `src`/`script`/`README.md`; `git/` không có ảnh; thiếu báo cáo (trừ khi `-DryRun`, khi đó chỉ cảnh báo); thư mục ảnh git thiếu một trong 3 thành viên (thư mục con tên `anh`, `minh`, `khoa`).
- Sau khi tạo zip: mở lại zip (`System.IO.Compression.ZipFile`) và in danh sách mục cấp gốc để kiểm chứng. Không ghi đè zip cũ trừ khi có `-Force`.
- Tạo `docs/v1/git-commits/README.md` hướng dẫn ngắn: mỗi thành viên đặt ảnh commit thật của mình vào `docs/v1/git-commits/<anh|minh|khoa>/`. **Không** tạo ảnh giả.
- Thêm `dist/` vào `.gitignore` nếu chưa có.

### Phần 2: khung báo cáo `docs/v1/report/BaoCao-V1-khung.md` (#27)
Markdown, để nhóm chuyển sang .docx/.pdf sau. Gồm đúng 5 mục của đề theo thứ tự trên, mỗi mục ghi **người phụ trách** và chỗ trống `[<tên> viết]`:
1. Thông tin nhóm: bảng tên, MSSV, vai trò (điền được từ dữ kiện ở trên), email/link GitHub để trống cho thành viên.
2. Danh sách công việc từng thành viên: bảng theo issue (#19–#30 V1) với cột người làm lấy từ issue/assignee; cột "Mô tả công việc" để trống.
3. Bảng đóng góp: bảng 3 dòng, cột % **để trống**, dòng tổng ghi "phải bằng 100".
4. Thiết kế CSDL: dẫn chỗ đặt ERD gộp và dictionary; liệt kê nguồn hiện có (`docs/v1/data-contract-a.md`, `docs/v1/khoa-data-contract-b.md`, contract C ở PR #55 chưa merge) và ghi "chờ #50 chốt và DDL tích hợp".
5. Danh sách màn hình: bảng theo ID của `screen-matrix.md` (A01–A13, B01–B10, C01–C08): ID, tên màn hình, file nguồn, ảnh (link markdown tới ảnh **có thật** trong repo). Màn hình chưa có ảnh ghi "chưa có ảnh". Cột "Mô tả" để trống cho chủ màn hình.

## Skill nên dùng
- Luôn bật: `caveman` (chat ngắn; script, tài liệu, `results/` viết đầy đủ) và `ponytail` (script ngắn nhất mà vẫn kiểm tra đủ; không bỏ kiểm tra thiếu thành phần).
- `superpowers:verification-before-completion` trước khi báo xong.

## Được sửa / tạo
- `scripts/package-v1.ps1` (mới), `docs/v1/git-commits/README.md` (mới), `docs/v1/report/BaoCao-V1-khung.md` (mới), `.gitignore` (chỉ thêm `dist/`).
- `results/T5.md` (tạo mới, **không commit**).

## Không được đụng
- `src/`, `script/`, `README.md`, `docs/ai-logs/`, `docs/ai-evidence/`, ảnh có sẵn, các file `docs/v1/*` khác.

## Tiêu chí xong
- [ ] `powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -DryRun` exit 0, in đủ cảnh báo thiếu (ảnh git, báo cáo).
- [ ] Đóng gói thật với báo cáo giả lập và ảnh giả lập **chỉ trong thư mục tạm ngoài repo** (`%TEMP%`), truyền bằng `-Report` và `-GitImages`: tạo zip, liệt kê gốc có `src/`, `script/`, `git/`, file báo cáo, `README.md`; xóa zip và dữ liệu giả sau khi thử.
- [ ] Thiếu `-Report` khi không `-DryRun` → exit khác 0. Thiếu thư mục một thành viên → exit khác 0.
- [ ] Khung báo cáo có đủ 5 mục, mọi link ảnh trỏ tới file tồn tại (kiểm tra bằng script nhỏ, ghi output).
- [ ] Commit trên `feature/v1-packaging` (không push), message tiếng Anh dạng `chore(release): ...` / `docs(report): ...`, **không** có dòng Co-Authored-By hay "Generated with". `results/T5.md` không nằm trong commit.

## Cách kiểm tra
Các lệnh ở mục tiêu chí; exit code khác 0 ở bước mong đợi thành công = task thất bại. Ghi lệnh và output thật vào `results/T5.md`.

## Bàn giao
Ghi `results/T5.md`: đã làm gì, file đổi, lệnh kiểm tra + output thật, vấn đề còn lại, và mục **"Giải thích cho vấn đáp"** (giải thích từng bước script bằng lời dễ hiểu). Commit, gửi `worker_done`.
