# ĐỒ ÁN CUỐI KỲ: HỆ THỐNG CHAT (CHAT SYSTEM) - NHÓM 14

**Bàn giao Final V2 ngày 12/12/2026** — **Tạm dừng dùng ZIP ef2f2ad do lỗi kiểm DB.** [Bản sửa #234 và kế hoạch đến 19/12](docs/v2/source-handoff-2026-12-12.md) · [Checklist Final V2](docs/v2/final-v2-checklist.md). Các ghi chú về bản V1 và giai đoạn triển khai bên dưới được giữ theo mốc lịch sử.


> **Full RC09/12:** [account/social/history/Admin/E2EE/fault/restore/live từ cùng ZIP](docs/v2/full-rc-progress-2026-12-09.md). Live RC46 đã đạt và inbox được người dùng xác nhận; còn review độc lập222 và hồ sơ/kiểm chéo chung.

> **V2 hiện hành09/12:** [Checklist Final V2](docs/v2/final-v2-checklist.md), [kết quả E2EE hai UserApp JVM cùng ZIP/restore](docs/v2/e2ee-userapp-rc-2026-12-09.md), [runbook](docs/v2/rc-acceptance-runbook.md). Backend/UI đã nối trong candidate222. Còn review độc lập head mới, full RC/live đúng artifact và hồ sơ nộp; phần V1/lượt kiểm cũ bên dưới giữ provenance theo thời điểm.

> Nhánh V2 Anh completion: xem [trạng thái kiểm chứng và phần còn chờ](docs/v2/anh-completion-status.md). Trước khi dùng script SDK/server, chạy `mvn dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'`. Server reset-enabled cần schema V1 tích hợp và đủ migration 001–007; không chạy lại script tạo schema trên DB có dữ liệu. SMTP/Gemini thật và chat C07 chưa được nghiệm thu chỉ từ bản build này.
> **Chạy bản ZIP V1:** dùng JDK 21 và `mvn clean verify`, rồi `mvn -Puser javafx:run` (hoặc `-Padmin`, `-Panh-preview`). SDK JAR trong `lib/` không bảo đảm có DLL Windows; nếu dùng `.bat`, đặt `JAVAFX_HOME` tới JavaFX Windows x64 SDK 21.0.2 đầy đủ. Xem [hướng dẫn JavaFX](docs/JAVAFX-SETUP.md). Ảnh commit trong ZIP nằm tại `git/<member>/`.

**DB V1 tích hợp:** schema 12 bảng trong `script/01_create_database_postgres.sql`, seed trong `script/02_dummy_data_postgres.sql`; chỉ chạy trên DB mới rỗng. Xem [thiết kế/ERD/từ điển](docs/v1/database-v1.md), [quyết định nhóm 15/11](docs/v1/decisions-2026-11-15.md) và [kiểm chứng](docs/v1/db-verification-2026-11-15.md). Schema khung cũ không được nâng cấp tự động; Compose chỉ init trên volume mới. V2 cần chạy Migrate sau khi có schema V1.

**Học phần:** Lập trình ứng dụng Java (LTUDJ) | **Lớp:** 24KTPM2  
**Khoa:** Công nghệ Thông tin, Trường Đại học Khoa học Tự nhiên, ĐHQG-HCM  
**Giảng viên phụ trách:** ThS. Hồ Tuấn Thanh  

---

## 1. THÔNG TIN THÀNH VIÊN NHÓM 14
1. **Phạm Nhựt Anh** - MSSV: 24127014 (Nhóm trưởng)  
2. **Nguyễn Tiến Minh** - MSSV: 24127079  
3. **Bùi Nguyễn Đăng Khoa** - MSSV: 24127421  

> *Kế hoạch phân công nhiệm vụ chi tiết và tiến độ từng giai đoạn được quản lý linh hoạt trên GitHub Projects của nhóm.*

---

## 2. NGĂN XẾP CÔNG NGHỆ CHÍNH THỨC (TECH STACK)
- **Giao diện (UI):** **JavaFX 21** + **Scene Builder** (chuẩn JavaFX Modena thuần, tương thích mọi phiên bản Scene Builder).
- **Backend:** **Java 21 LTS** thuần, kiến trúc MVC & DAO pattern.
- **Truyền thông mạng:** **Socket TCP có bảo mật TLS (TLSv1.3/TLSv1.2)** với chứng chỉ số PKCS12 tự ký đóng gói sẵn.
- **Cơ sở dữ liệu:** **PostgreSQL 16** (kết nối qua JDBC Driver `org.postgresql:postgresql:42.7.2`).
- **Quản lý dự án:** GitHub (Code & PR) + GitHub Projects (Bảng Kanban) + Google Drive (Tài liệu/Báo cáo).
- **Quản lý thư viện:** Maven 3.9+ (`pom.xml`).
- **Quy chuẩn làm việc nhóm:** Xem chi tiết tại [CONTRIBUTING.md](CONTRIBUTING.md).
- **Quy ước giao diện và CSS:** [UI-CSS-GUIDELINES.md](docs/UI-CSS-GUIDELINES.md) và token màu chung tại `src/main/resources/com/group14/common/styles/tokens.css`.
- **Phân chia vai trò và kế hoạch:** [Vai trò V1](docs/TEAM-ROLES-V1.md) · [Chuẩn bị họp](docs/HOP-NHOM-CHUAN-BI-NOP-LAN-1.md).

---

## 3. CẤU TRÚC THƯ MỤC VÀ FILE

| Đường dẫn | Mục đích |
|---|---|
| `src/main/java/com/group14/admin/` | Điểm khởi chạy và mã nguồn giao diện quản trị; `controllers/` chứa controller dashboard. |
| `src/main/java/com/group14/user/` | Điểm khởi chạy và mã nguồn giao diện người dùng; `controllers/` chứa controller chat. |
| `src/main/java/com/group14/server/` | `ServerMain.java`, điểm khởi chạy socket server. |
| `src/main/java/com/group14/common/` | Thành phần dùng chung: cấu hình, model và TLS security. |
| `src/main/resources/com/group14/` | FXML trong `admin/views/`, `user/views/`; CSS trong `admin/styles/`, `user/styles/`. Hiện có một dashboard Admin và một view chat User. |
| `certs/` | TLS demo dùng `server-keystore.p12` và `client-truststore.p12`. |
| `script/01_create_database_postgres.sql` | DDL PostgreSQL; tạo 12 bảng tích hợp miền A/B/C theo `docs/v1/database-v1.md`. |
| `script/02_dummy_data_postgres.sql` | Dữ liệu mẫu PostgreSQL. |
| `scripts/compile.bat` | Biên dịch bằng JDK/JavaFX cục bộ vào `bin/`. |
| `scripts/run-server.bat` | Chạy socket server. |
| `scripts/run-user.bat`, `scripts/run-admin.bat` | Chạy hai ứng dụng JavaFX. |
| `config.properties` | Cấu hình chạy ở gốc: socket, DB và tích hợp ngoài. Không lưu secrets thật trong Git. |
| `release/config.properties` | Cấu hình trong khu vực chuẩn bị phát hành; rà soát trước khi đóng gói. |
| `docker-compose.yml` | Khai báo PostgreSQL 16, cổng 5432, volume và script khởi tạo. |
| `pom.xml` | Cấu hình Maven, Java 21, JavaFX và các dependency. |
| `lib/` | JavaFX SDK 21.0.2 và PostgreSQL JDBC dùng bởi script `.bat`. |
| `docs/` | Quy tắc AI, quy ước tên, workflow, kế hoạch nộp, vai trò và log/minh chứng AI. |
| `CONTRIBUTING.md` | Quy tắc nhánh, commit, pull request và đóng góp. |
| `bin/`, `target/` | Đầu ra build, bị `.gitignore` loại khỏi Git. |


## 4. HƯỚNG DẪN KHỞI CHẠY HỆ THỐNG

**Cấu hình JavaFX dùng chung:** JDK 21 + JavaFX 21.0.2. Xem [JAVAFX-SETUP.md](docs/JAVAFX-SETUP.md) để chạy bằng SDK Windows hoặc Maven. Maven có các profile `user`, `admin`, `anh-preview`: `mvn -Puser javafx:run`, `mvn -Padmin javafx:run`, `mvn -Panh-preview javafx:run`. Prototype phần A: `scripts/run-anh-preview.bat`; chưa yêu cầu DB/server.

1. **Chuẩn bị PostgreSQL 16.** Với bản ZIP, dùng README-RUN.md ở thư mục gốc. Khi chạy từ repo, tạo DB rỗng `chat_system_group14`, cấu hình pgpass và chạy trong PowerShell từ gốc repo.
   ```powershell
   $env:PGHOST='localhost'
   $env:PGPORT='5432'
   $env:PGUSER='postgres'
   $env:PGDATABASE='chat_system_group14'
   .\scripts\v2-db.ps1 -Mode Fresh -Demo
   ```
   - Bỏ `-Demo` nếu không cần dữ liệu mẫu. Với dữ liệu mẫu, dùng tài khoản `admin` và mật khẩu thử ở dòng 2 của `script/02_dummy_data_postgres.sql`.
   - Docker Compose chỉ tạo nền V1 và seed trên volume mới. Sau khi PostgreSQL sẵn sàng, dùng các biến PG ở trên và chạy `.\scripts\v2-db.ps1 -Mode Migrate` từ máy chủ để áp dụng 001–007. Với DB V1 đã có dữ liệu, sao lưu trước khi chạy Migrate. Không chạy Fresh trên DB đã khởi tạo.
   - Đặt `db.url`, `db.user`, `db.password` trong config.properties khớp DB thực tế. Nếu dùng Compose, đồng bộ mật khẩu trong pgpass và config cục bộ với POSTGRES_PASSWORD khi khởi tạo volume. Không đưa mật khẩu thật vào Git.
2. **Biên dịch từ repo.** Đặt JAVAFX_HOME tới JavaFX SDK Windows 21.0.2, chạy `mvn dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'` rồi `.\scripts\compile.bat`.
3. **Khởi chạy.** Mở `.\scripts\run-server.bat` trước, sau đó mở `.\scripts\run-user.bat` và `.\scripts\run-admin.bat` từ các cửa sổ riêng. Đăng nhập đúng vai trò. Cổng và TLS theo cấu hình.

---

## 5. PHỤ LỤC: BÁO CÁO SỬ DỤNG AI & QUÁ TRÌNH NÂNG CẤP BẢN THÂN
*(Tuân thủ nghiêm ngặt Quy định sử dụng AI của Khoa CNTT - HCMUS và thông báo của ThS. Hồ Tuấn Thanh)*

> **Quy định nộp bài:** Báo cáo sử dụng AI được tích hợp trực tiếp vào file `README.md` tại thư mục gốc của đồ án khi nộp bài. Nhật ký chi tiết và minh chứng gốc dạng văn bản hoặc ảnh của từng thành viên được duy trì độc lập tại `docs/ai-logs/` và `docs/ai-evidence/`.

---

### 4.1. Thành viên 1: Phạm Nhựt Anh — MSSV 24127014

**Tuyên bố B:** Có dùng Codex/ChatGPT (V1–V2) và Antigravity (rà soát/điều phối 09/12). Model/giờ cũ chưa có nguồn được ghi là chưa xác minh. Hai chuyên đề TLS/PostgreSQL trước đây ghi nhầm Gemini đã đính chính, giữ bản gốc trong lịch sử.

Nhật ký [member1](docs/ai-logs/member1_24127014_anh-ai-log.md) tổ chức `#001–#051` theo từng phiên/chuyên đề; [chỉ mục evidence](docs/ai-evidence/member1_24127014/README.md), [kết quả V1](docs/ai-evidence/member1_24127014/v1-closeout-result.md), [tự ôn](docs/ai-evidence/member1_24127014/LEARNING-GUIDE.md).

| Mã | Giai đoạn/chuyên đề | Thời gian | Evidence |
|---|---|---|---|
| #001 | Chuyên đề TLS cũ | Chưa xác minh ngày/giờ | [session-v1-closeout-prompts.md](docs/ai-evidence/member1_24127014/session-v1-closeout-prompts.md) |
| #002 | Chuyên đề PostgreSQL cũ | Chưa xác minh ngày/giờ | [session-v1-closeout-prompts.md](docs/ai-evidence/member1_24127014/session-v1-closeout-prompts.md) |
| #003 | Tài liệu, phân công và CI | 31/10/2026 theo bản ghi cũ; giờ/model chưa đối chiếu gốc | [conversation-prompts-undated.md](docs/ai-evidence/member1_24127014/conversation-prompts-undated.md) |
| #004 | Checkpoint phần A và JavaFX | 05/11/2026 theo tài liệu thao tác; thiếu giờ từng tin | [2026-11-05-independent-v1.md](docs/ai-evidence/member1_24127014/2026-11-05-independent-v1.md) |
| #005 | Rà bố cục và responsive | 07/11/2026 theo nhật ký; thiếu giờ từng tin | [conversation-prompts-undated.md](docs/ai-evidence/member1_24127014/conversation-prompts-undated.md) |
| #006 | Đồng bộ UI ba miền | 11–12/11/2026 theo nhật ký; thiếu giờ từng tin | [conversation-prompts-undated.md](docs/ai-evidence/member1_24127014/conversation-prompts-undated.md) |
| #007 | Review, evidence và luồng ứng dụng | 14/11/2026 theo file evidence; thiếu giờ từng tin | [session-2026-11-14-prompts.md](docs/ai-evidence/member1_24127014/session-2026-11-14-prompts.md) |
| #008 | Chốt DB và hoàn thiện UI | 15/11/2026 theo biên bản/kiểm chứng; không có giờ chat đầy đủ | [db68-rereview-2026-11-15.md](docs/ai-evidence/member1_24127014/db68-rereview-2026-11-15.md) |
| #009 | Kiểm repo, review Minh và đính chính AI | 16/11/2026 theo bản ghi closeout; thiếu giờ từng tin | [session-v1-closeout-prompts.md](docs/ai-evidence/member1_24127014/session-v1-closeout-prompts.md) |
| #010 | Gallery, báo cáo và sửa package | 17/11/2026 theo phiên hiện tại; thiếu giờ từng tin | [session-2026-11-17-prompts.md](docs/ai-evidence/member1_24127014/session-2026-11-17-prompts.md) |
| #011 | Rà toàn bộ hồ sơ theo mẫu Minh | 17/11/2026 theo phiên hiện tại; không có giờ/phút tin nhắn | [session-2026-11-17-prompts.md](docs/ai-evidence/member1_24127014/session-2026-11-17-prompts.md) |
| #012 | Lập kế hoạch V2, tạo task/Project và kiến trúc #87 và JDBC #88 | 27/11/2026 theo hội thoại, không có giờ từng prompt | [evidence](docs/ai-evidence/member1_24127014/session-2026-11-27-v2.md) |
| #013 | Đăng ký thật, BCrypt và kiểm PostgreSQL16 cho #93 | 29/11/2026 theo hội thoại, không có giờ từng prompt | [evidence](docs/ai-evidence/member1_24127014/session-2026-11-29-registration.md) |
| #014 | Xác thực và log đăng nhập PostgreSQL16 cho #94 | 29/11/2026 theo hội thoại, không có giờ từng prompt | [evidence](docs/ai-evidence/member1_24127014/session-2026-11-29-authentication.md) |
| #015 | Review nền mạng, tích hợp session và UI đăng ký/đăng nhập thật #94/#95 | 30/11/2026 theo hội thoại, không gán giờ từng prompt | [evidence](docs/ai-evidence/member1_24127014/session-2026-11-30-auth-integration.md) |
| #016 | Re-review F04/F05, sửa review #147, EOF và deadlock client | 01/12/2026 theo hội thoại, không gán giờ từng prompt | [evidence](docs/ai-evidence/member1_24127014/session-2026-12-01-auth-rereview.md) |
| #017 | Hồ sơ cá nhân thật #96, kiểm transaction/quyền và UI | 01/12/2026 theo hội thoại, không gán giờ từng prompt | [evidence](docs/ai-evidence/member1_24127014/session-2026-12-01-profile.md) |
| #018–#021 | Sửa review auth, đổi mật khẩu A05, lý thuyết Java/bytecode, thu hồi phiên liên phân hệ | 02/12/2026 theo hội thoại, không gán giờ prompt | [auth](docs/ai-evidence/member1_24127014/session-2026-12-02-auth-review.md), [password](docs/ai-evidence/member1_24127014/session-2026-12-02-password.md), [theory](docs/ai-evidence/member1_24127014/session-2026-12-02-theory-readiness.md), [revocation](docs/ai-evidence/member1_24127014/session-2026-12-02-session-revocation.md) |
| #022–#028 | Social S01–S03, sửa gate phân tầng, presence bạn bè, social/SMTP/LLM và tích hợp (#177/#178) | 03–04/12/2026 theo hội thoại, không gán giờ prompt | [S01](docs/ai-evidence/member1_24127014/session-2026-12-03-social-directory.md), [S02](docs/ai-evidence/member1_24127014/session-2026-12-03-friendship-actions.md), [S03](docs/ai-evidence/member1_24127014/session-2026-12-04-blocking.md), [completion](docs/ai-evidence/member1_24127014/session-2026-12-04-anh-completion.md), [acceptance](docs/ai-evidence/member1_24127014/session-2026-12-04-integration-acceptance.md) |
| #029–#034 | Release preflight, DIRECT C07, fault DIRECT, ghép M2, GROUP thường và đồng bộ UI V1 | 05–07/12/2026 theo hội thoại, không gán giờ prompt | [preflight](docs/ai-evidence/member1_24127014/release-preflight-2026-12-05/), [C07](docs/ai-evidence/member1_24127014/live-direct-2026-12-05/), [fault](docs/ai-evidence/member1_24127014/direct-failure-2026-12-06/), [M2](docs/ai-evidence/member1_24127014/m2-workspace-2026-12-06/), [group](docs/ai-evidence/member1_24127014/group-send-2026-12-07/), [UI](docs/ai-evidence/member1_24127014/ui-unification-2026-12-07/) |
| #035–#038 | Usability/consistency UI, recheck #217/#223, review #209/#216–#221 và tích hợp E2EE V2 | 08/12/2026 theo hội thoại, không gán giờ prompt | [usability](docs/ai-evidence/member1_24127014/ui-usability-2026-12-08/), [recheck](docs/ai-evidence/member1_24127014/deadlock-ui-recheck-2026-12-08/), [review](docs/ai-evidence/member1_24127014/review-216-220-221-2026-12-08/), [execution](docs/ai-evidence/member1_24127014/anh-v2-execution-2026-12-08/) |
| #039–#045 | E2EE UserApp ZIP, Full RC + live RC46, checklist 57 dòng, L03 callback chậm, LiteralPath, native psql, 14 reviews & packager fix | 09/12/2026 theo hội thoại, không gán giờ prompt | [e2ee-rc](docs/ai-evidence/member1_24127014/e2ee-userapp-rc-2026-12-09/), [full-rc](docs/ai-evidence/member1_24127014/full-rc-2026-12-09/), [checklist](docs/ai-evidence/member1_24127014/checklist-sync-2026-12-09/), [L03](docs/ai-evidence/member1_24127014/llm-composer-rc-2026-12-09/), [literal](docs/ai-evidence/member1_24127014/literal-rc-2026-12-09/), [native](docs/ai-evidence/member1_24127014/anh-scope-native-2026-12-09/), [reviews](docs/ai-evidence/member1_24127014/requested-reviews-2026-12-09/) |
| #046 | Rà repo/`Final Project.pdf`/Project #2, dọn board, approve PR `#219`, Prerelease `v2-rc-4ce7b0b`, điều phối `#206`/`#186` và chuẩn hóa AI log/Phụ lục | 09/12/2026 (20:50–21:48 ICT) | [Phiên #046](docs/ai-logs/member1_24127014_anh-ai-log.md#phi%C3%AAn-046--ki%E1%BB%83m-tra-repofinal-project-d%E1%BB%8Dn-project-2-prerelease-rc-v%C3%A0-chu%E1%BA%A9n-h%C3%B3a-ai-log-09122026) |
| #047 | Kiểm hai thứ tự gửi tin và đổi chế độ mã hóa | 12/12/2026, ICT | [Phiên #047](docs/ai-evidence/member1_24127014/final-v2-1212/047.md) |
| #048 | Đối chiếu GitHub và nghiệm thu bản dựng lại | 12/12/2026, ICT | [Phiên #048](docs/ai-evidence/member1_24127014/final-v2-1212/048.md) |
| #049 | Hiệu đính báo cáo và chuẩn bị cuộc họp | 12/12/2026, ICT | [Phiên #049](docs/ai-evidence/member1_24127014/final-v2-1212/049.md) |
| #050 | Chốt mã nguồn và hồ sơ Git để bàn giao | 12/12/2026, ICT | [Phiên #050](docs/ai-evidence/member1_24127014/final-v2-1212/050.md) |
| #051 | Sửa lỗi cài DB từ ZIP và kiểm lại bằng chứng Git | 12/12/2026, ICT | [Phiên #051](docs/ai-evidence/member1_24127014/final-v2-1212/051.md) |

Cập nhật UI 08/12/2026: [prompt và vai trò AI](docs/ai-evidence/member1_24127014/ui-usability-2026-12-08/prompts.md), [kết quả và giới hạn](docs/v2/ui-usability-2026-12-08.md). AI hỗ trợ chỉnh code/CSS và chạy kiểm; không dùng các thao tác tự động để xác nhận sinh viên đã tự làm/hiểu bài. Phần tự giải thích và review thay đổi mới còn cần thành viên xác nhận.

Rà UI bổ sung cùng ngày theo phản hồi button trắng hơn: [thay đổi, phạm vi kiểm và lỗi đã sửa](docs/v2/ui-consistency-followup-2026-12-08.md). AI tiếp tục hỗ trợ code/CSS, kiểm form Admin qua DB tạm và xem ảnh render; không xác nhận thay nghiệm thu tay hoặc việc sinh viên đã đọc hiểu.

Review217/223 tiếp ngày08/12: [kết quả/thực tế](docs/v2/deadlock-ui-recheck-2026-12-08.md), [prompt/log/repro](docs/ai-evidence/member1_24127014/deadlock-ui-recheck-2026-12-08/). Codex kiểm head mới223/65825ed, core UI đạt nhưng ca creator-leaves/reopen FAIL đường xác minh historical sender;217 chưa push sửa deadlock. Chưa ghép chuỗi E2EE, không nhận full suite/RC hoặc sinh viên đã tự kiểm/hiểu bài.

Review tiếp #216/#220/#221 ngày08/12: [kết quả và giới hạn](docs/v2/review-216-220-221-2026-12-08.md), [prompt/log/ảnh/repro](docs/ai-evidence/member1_24127014/review-216-220-221-2026-12-08/). Codex hỗ trợ review, chạy kiểm và ghép riêng thẻ AI #216 vào #222; approve test #221 nhưng chưa ghép do parent E2EE bị chặn; request changes #220 vì output cũ còn store ngoài allowlist. Giữ các log timeout của #221 cạnh hai lượt PASS, không nhận full V2/RC hoặc sinh viên đã tự nghiệm thu/hiểu bài.

Anh đã xác nhận đọc/test UI và kiến thức FXML/controller/CSS, responsive, JDK/JavaFX/Maven, DB và quy trình PR; không nhận lệnh tự động hoặc native test của reviewer là Anh tự làm. Evidence có nhãn trích chọn/tổng hợp, chưa phải full transcript.

<details>
<summary>Ghi chép README trước đính chính — giữ nguyên để đối chiếu, không dùng làm khai báo hiện hành</summary>

### 4.1. Thành viên 1: Phạm Nhựt Anh - MSSV: 24127014 (Nhóm trưởng)

> Cập nhật 14/11: người dùng xác nhận evidence văn bản được chấp nhận. [Chỉ mục evidence Anh](docs/ai-evidence/member1_24127014/README.md) lưu prompt trích chọn, yêu cầu và kết quả theo cách Minh. Gemini #001/#002 cũ chưa có lịch sử gốc để đối chiếu; không dùng prompt Codex mới để xác nhận thay. Tự đánh giá cần Anh kiểm chứng. Theo dõi V1 tại [checklist](docs/v1/v1-finalization-status.md).
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member1_24127014_anh-ai-log.md](docs/ai-logs/member1_24127014_anh-ai-log.md)

#### Bảng tổng hợp các phiên làm việc với AI:
| Mã phiên | Ngày giờ (ICT) | Công cụ AI | Mục đích sử dụng | Minh chứng |
| :---: | :---: | :---: | :--- | :--- |
| **#001** | 2026-10-26 14:00 | Google Gemini Assistant | Tư vấn kiến trúc TCP Socket bảo mật với TLS (SSLServerSocket) | Chưa có lịch sử gốc; [ghi chú đối chiếu](docs/ai-evidence/member1_24127014/README.md) |
| **#002** | 2026-10-26 14:45 | Google Gemini Assistant | Chuyển đổi mô hình CSDL từ MySQL sang PostgreSQL 16 (SERIAL, Index FTS) | Chưa có lịch sử gốc; [ghi chú đối chiếu](docs/ai-evidence/member1_24127014/README.md) |
| **V1 — Codex (trích chọn)** | Lượt cũ chưa có timestamp | Codex Desktop | Repo, JavaFX, DB A, UI và review V1 | [prompt](docs/ai-evidence/member1_24127014/conversation-prompts-undated.md), [task](docs/ai-evidence/member1_24127014/V1-task.md), [result](docs/ai-evidence/member1_24127014/V1-result.md) |
| **14/11/2026** | Không có giờ/phút từng tin | OpenAI Codex, Codex Desktop | Review/merge được đồng ý, evidence văn bản | [prompt](docs/ai-evidence/member1_24127014/session-2026-11-14-prompts.md), [result](docs/ai-evidence/member1_24127014/V1-result.md) |


#### Chi tiết các phiên làm việc tiêu biểu:
- **Phiên #001 (Thiết lập Socket TCP TLS):** 
  - *Prompt:* *"Tôi cần thiết lập Socket TCP có mã hóa TLS trong Java 21 bằng SSLServerSocket và SSLSocket sử dụng chứng chỉ tự ký PKCS12 (.p12)..."*
  - *AI hỗ trợ:* Gợi ý lệnh `keytool` tạo keystore PKCS12 và luồng khởi tạo `KeyStore`, `KeyManagerFactory`, `SSLContext`.
  - *Sinh viên tự làm & kiểm chứng:* Ở phiên cũ, tự chạy lệnh tạo chứng chỉ vào `src/main/resources/certs/chat_keystore.p12` với mật khẩu riêng, viết `TLSUtil.java` dùng chung kèm cờ Dual-Mode trong `config.properties`, kiểm thử bắt tay TLS qua port `8814`.
  - *Minh chứng:* `docs/ai-evidence/member1_24127014/screenshot-001-tls-setup.png`
- **Phiên #002 (PostgreSQL Schema & FTS):**
  - *Prompt:* *"So sánh cú pháp bảng tin nhắn và chỉ mục tìm kiếm full-text giữa MySQL và PostgreSQL..."*
  - *AI hỗ trợ:* Hướng dẫn dùng `SERIAL`, `TIMESTAMP WITH TIME ZONE`, hàm `to_tsvector` và chỉ mục `GIN`.
  - *Sinh viên tự làm & kiểm chứng:* Viết hoàn thiện `script/01_create_database_postgres.sql`, kiểm tra các ràng buộc khóa ngoại `ON DELETE CASCADE`, thiết lập `docker-compose.yml` chạy local.
  - *Minh chứng:* `docs/ai-evidence/member1_24127014/screenshot-002-postgres-schema.png`

#### Bản thân tôi đã nâng cấp được gì nhờ sử dụng AI?
1. **Làm chủ kỹ thuật Bảo mật mạng trong Java:** Hiểu sâu bản chất bắt tay TLS (TLS Handshake), cách nạp và quản lý chứng chỉ số bằng Java Keystore (`.p12`) thay vì chỉ giao tiếp văn bản trần (Plaintext) như bài tập cơ bản.
2. **Nâng cao năng lực Quản trị CSDL PostgreSQL:** Biết cách khai thác tính năng tìm kiếm văn bản toàn phần (Full-Text Search) với `tsvector` và chỉ mục `GIN`, hiểu cách viết câu truy vấn đệ quy cho mạng xã hội bạn bè.
3. **Tư duy Kiến trúc Hệ thống:** Biết cách tách bạch các tầng cấu hình, tầng bảo mật và tầng truyền thông độc lập theo chuẩn công nghiệp.

---


</details>

### 4.2. Thành viên 2: Nguyễn Tiến Minh - MSSV: 24127079
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member2_24127079_minh-ai-log.md](docs/ai-logs/member2_24127079_minh-ai-log.md)

#### Bảng tổng hợp các phiên làm việc với AI:
| Mã phiên | Ngày giờ (ICT) | Công cụ AI | Mục đích sử dụng | Minh chứng |
| :---: | :---: | :---: | :--- | :--- |
| **#001** | 2026-11-04 21:17–22:07 | Claude Code (Opus 5.5) điều phối + Codex CLI (gpt-6.1-terra, effort high) qua Orca | Làm lại giao diện chat User (#25, #26), review chéo và sửa lỗi | [T1-task](docs/ai-evidence/member2_24127079/T1-task.md), [T1-result](docs/ai-evidence/member2_24127079/T1-result.md), [T2-task](docs/ai-evidence/member2_24127079/T2-task.md), [T2-result](docs/ai-evidence/member2_24127079/T2-result.md), [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-04-prompts.md) |
| **#002** | 2026-11-04 22:12 | Claude Code (Opus 5.5) | Hoàn tất CI build check (#31), lập lộ trình học | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-04-prompts.md), PR #35 |
| **#003** | 2026-11-04 21:02–21:13 | Claude Code (Opus 5.5) | Đọc quy định AI của môn, thiết lập quy trình làm việc với AI, xem tiến độ issue | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-04-prompts.md) |
| **#004** | 2026-11-04 23:52–23:57; 2026-11-05 20:42–21:09 | Claude Code (Opus 5.5) | Giải thích lộ trình học, soạn tài liệu học `LEARNING-GUIDE.md`, cập nhật AI log | [LEARNING-GUIDE](docs/ai-evidence/member2_24127079/LEARNING-GUIDE.md), [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-04-05-prompts.md) |
| **#005** | 2026-11-07 21:01–21:19 | Claude Code (Opus 5.5) | Đối chiếu tiến độ với đề và kế hoạch họp, xem UI nhánh của Khoa và kiểm tra xung đột | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-07-09-prompts.md) |
| **#006** | 2026-11-09 02:06–02:33 | Claude Code (Opus 5.5) điều phối + Codex CLI (gpt-6.1-sol, effort medium) qua Orca | Thiết kế DB miền C (#49), xác nhận inventory C (#44) | [T3-task](docs/ai-evidence/member2_24127079/T3-task.md), [T3-result](docs/ai-evidence/member2_24127079/T3-result.md), [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-07-09-prompts.md), PR #55 |
| **#007** | 2026-11-09 02:43–08:45 | Claude Code (Opus 5.5) điều phối + Codex CLI (gpt-6.1-sol, effort medium) qua Orca | Giải thích ERD, chốt quy tắc vào lại nhóm, README mục 4.2, nút AI chỉnh câu (11h), script ZIP và khung báo cáo | [T4-task](docs/ai-evidence/member2_24127079/T4-task.md), [T4-result](docs/ai-evidence/member2_24127079/T4-result.md), [T5-task](docs/ai-evidence/member2_24127079/T5-task.md), [T5-result](docs/ai-evidence/member2_24127079/T5-result.md), [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-07-09-prompts.md), PR #55, #56, #57 |
| **#008** | 2026-11-09 13:55–14:03; 2026-11-11 21:19–22:55 | Claude Code (Opus 5.5) | Cập nhật tiến độ issue/board, review PR #58–#60, phản hồi #53/#50/#45, bổ sung khung báo cáo #56 và chuyển lên Google Docs, chạy thử UI PR #60, ảnh commit #28 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-09-11-prompts.md), PR #56, #58, #59, #60, #53 |
| **#009** | 2026-11-11 22:56; 2026-11-12 19:54–20:27; 2026-11-13 12:08–12:29; 2026-11-14 18:36–18:44; 2026-11-15 01:12–01:37 | Claude Code (Opus 5.5) điều phối + Codex CLI (gpt-6.1-terra, effort high) qua Orca | Chạy thử và approve #60, merge #58, sửa ZIP #56, điền phần Minh trong báo cáo Google Docs, review #62/#64, sửa composer #63 theo review | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-11-15-prompts.md), [T6-task](docs/ai-evidence/member2_24127079/T6-task.md), [T6-result](docs/ai-evidence/member2_24127079/T6-result.md), PR #56, #58, #60, #62, #63, #64, #65 |
| **#010** | 2026-11-15 01:49; 2026-11-15 09:42–11:06 | Claude Code (Opus 5.5) | Sửa evidence #66 theo review, sửa viền dòng thành viên (#67), review/approve #64 và #69, review miền C của #68, cập nhật C05 và tỷ lệ đóng góp trên Google Docs | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-15-prompts.md), PR #62, #64, #66, #67, #68, #69 |
| **#011** | 2026-11-15 11:17–11:43; 2026-11-15 17:02–18:37 | Claude Code (Opus 5.5) | Re-review #64 (request changes rồi approve), đóng #49, merge #69 cho Khoa; review/approve #71 và #72 (kiểm DPI bằng lệnh), đóng #44, sửa C05 (#73), comment #52 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-15b-prompts.md), PR #64, #69, #71, #72, #73 |
| **#012** | 2026-11-15 18:42–19:09; 2026-11-16 00:32–01:54; 2026-11-16 13:28–13:45 | Claude Code (Opus 5.5) | Script và lần chạy bằng chứng PostgreSQL 16 (#52), comment #52, nhắc Anh review #73/#74, tick checklist issue, định dạng báo cáo V1 trên Google Docs, chụp bổ sung ảnh màn hình miền C, review #75 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-15c-16-prompts.md), issue #52, PR #73, #74, #75 |
| **#013** | 2026-11-17 15:25–23:31 | Codex (gpt-6.1-sol, effort medium) qua Orca | Cập nhật tiến độ issue, review toàn dự án và PR #78, test tương tác, kiểm JDK 21, scale 125%/150%, PostgreSQL 16, server; gửi kết quả cho Anh trên #78 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-17-prompts.md), [review](docs/ai-evidence/member2_24127079/PR78-REVIEW-PROJECT-2026-11-17.md), [kết luận](docs/ai-evidence/member2_24127079/PR78-FINAL-REVIEW-2026-11-17.md), PR #78 |
| **#014** | 2026-11-18 12:30; 2026-11-18 23:09–23:25; 2026-11-20 00:57–01:05; 2026-11-20 14:33–15:59 | Claude Code (Opus 5.5), qua bot Orca `chatServer` ngày 20/11 | Kiểm tra báo cáo V1, ghi log #013 và mở PR #79, cập nhật Phụ lục A/dòng #29 trên Google Docs, merge #79, nhắc Khoa phần còn thiếu; sửa ngắt trang cuối báo cáo (#80), dọn 35 nhánh remote, tách V1/V2 trên GitHub Project, review và merge PR #83, đóng #81 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-18-20-prompts.md), PR #79, PR #83 |
| **#015** | 2026-11-29 23:47–2026-11-30 00:33 | Claude Code (Opus 5.5) | Tổng hợp task V2, review #139/#142, F03 TLS truststore (#89), F04 server ClientHandler/dispatcher/phiên (#90), F05 client transport (#91) | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-29-30-prompts.md), PR #143, #144, #145 |
| **#016** | 2026-11-30 10:14–12:33 | Claude Code (Opus 5.5) | Dọn issue V1 và view GitHub Project, sửa F05 (#145) và F04 (#144) theo review, review lại #139 và review #147 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-30-prompts.md), PR #144, #145 |
| **#017** | 2026-11-30 12:37–13:06; 2026-12-01 09:53–09:56 | Claude Code (Opus 5.5) | C01 phần server (#111): danh sách hội thoại, mở DIRECT duy nhất, check 47 mục và đột biến; mở PR #149 gán Anh review | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-11-30b-12-01-prompts.md), [mô tả PR](docs/ai-evidence/member2_24127079/pr149-description-2026-11-30.md), PR #149 |
| **#018** | 2026-12-01 09:58–12:00 | Claude Code (Opus 5.5) | C02, C04, C05, C06 phần server; sửa F05 (#145) và C01 (#149) theo review; merge #143, #144, #146, #148; đề xuất quy tắc C01/C02 cho nhóm | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-01-prompts.md), [mô tả PR và comment](docs/ai-evidence/member2_24127079/prs-comments-2026-12-01.md), PR #153, #157, #158, #159 |
| **#019** | 2026-12-01 12:04–21:08 | Claude Code (Opus 5.5) | Merge F05 #145; sửa điểm 2 review #149 (người nhận thấy DIRECT sau tin đầu) trên chuỗi C01→C06 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-01-p2-prompts.md), [comment #149](docs/ai-evidence/member2_24127079/prs-comments-2026-12-01-p2.md), PR #145, #149, #153 |
| **#020** | 2026-12-01 21:10–22:16 | Claude Code (Opus 5.5) | R01 đóng JAR Server/User/Admin, cấu hình ngoài (#132); review #147, #161; approve lại #139 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-01-p3-prompts.md), [review và mô tả PR](docs/ai-evidence/member2_24127079/reviews-prs-2026-12-01-p3.md), PR #163 |
| **#021** | 2026-12-02 07:55–11:20 | Claude Code (Opus 5.5) | Sửa log #017 (PR #150) theo Anh; re-review và approve #147 (login timeout), #161 (lifecycle hồ sơ) | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-02-prompts.md), [review và comment](docs/ai-evidence/member2_24127079/reviews-prs-2026-12-02.md), PR #147, #150, #161 |
| **#022** | 2026-12-03 08:25–08:35 | Claude Code (Opus 5.5) | Chụp ảnh JAR R01 chạy từ `release/` (UI V1); review và approve #170 (thu hồi phiên sau commit) | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-03-prompts.md), [review](docs/ai-evidence/member2_24127079/reviews-prs-2026-12-03.md), [ảnh R01](docs/ai-evidence/member2_24127079/r01-screenshots/), PR #170 |
| **#023** | 2026-12-03 22:34–22:45 | Claude Code (Opus 5.5) | Tổng hợp tiến độ nhóm; approve #171 (S01), #172 (S02); nhắc review #149, #153, #157–#159, #163 và đề nghị merge chuỗi PR nền | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-03-prompts.md), [review và comment](docs/ai-evidence/member2_24127079/reviews-prs-2026-12-03.md), PR #171, #172 |
| **#024** | 2026-12-04 12:29–12:49 | Claude Code (Opus 5.5) | Approve lại #169, #171, #172 sau bản sửa của Anh; chốt cách làm G05 (chờ #165, khóa `FOR SHARE` theo thứ tự G03) và viết spec T7 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-04-prompts.md), [review](docs/ai-evidence/member2_24127079/reviews-prs-2026-12-04.md), [spec T7](docs/ai-evidence/member2_24127079/T7-task.md), PR #169, #171, #172 |
| **#025** | 2026-12-06 23:26–23:47 | Claude Code (Opus 5.5) | Tổng hợp tiến độ nhóm; approve #176 (S03), review G03 trong #165; hỏi Anh về C07 và chuỗi C01–C06 (#180); đề xuất lịch merge (#139); sửa spec G05 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-06-prompts.md), [review và comment](docs/ai-evidence/member2_24127079/reviews-prs-2026-12-06.md), PR #176, #165, #180, #139 |
| **#026** | 2026-12-07 21:58–22:15; 2026-12-08 13:43–14:45 | Claude Code (Opus 5.5) + Codex CLI (gpt-6.2-sol, high) qua Orca | Sửa #163 (R01) và mô tả #149; approve #207/#208 phần Admin; Codex làm CODE-04/05, mở PR #209; cập nhật giờ sprint #186 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-07-08-prompts.md), [review và comment](docs/ai-evidence/member2_24127079/reviews-prs-2026-12-07-08.md), PR #163, #207, #208, #209 |
| **#027** | 2026-12-08 14:47–17:10 | Claude Code (Opus 5.5) + Codex CLI (gpt-6.2-sol, high) qua Orca | Khung AI (#212 draft, #216); review #211/#215; contract E2EE Minh chốt; Codex làm CODE-09 #217 và CODE-10 #218; hook dùng lại worktree | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-08-027-prompts.md), [T10](docs/ai-evidence/member2_24127079/T10-result.md), [T11](docs/ai-evidence/member2_24127079/T11-result.md) |
| **#028** | 2026-12-08 17:18–23:00 | Claude Code (Opus 5.5) + Codex CLI (gpt-6.2-sol, high) qua Orca | CODE-14 #221; chuẩn bị CODE-17 #220; sửa #217/#218/#220 theo review của Anh (T14/T15 Claude tự sửa vì Codex lỗi khởi động); Codex review chéo T16; T17 deadlock #217 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-08-028-prompts.md), [T12](docs/ai-evidence/member2_24127079/T12-result.md), [T13](docs/ai-evidence/member2_24127079/T13-result.md), [T16](docs/ai-evidence/member2_24127079/T16-result.md) |
| **#029** | 2026-12-09 21:32 – 2026-12-11 14:05 (nhiều đợt) | Claude Code (Opus 5.5) + Codex CLI (gpt-6.2-sol, medium) qua Orca | Chặn OutDir #224; Codex review E2EE của Khoa (T18), approve #222/#225; đóng bundle code (T19, #227, #206, sha `31771C46…88E1`); dọn nhánh và PR đã vào `dev` | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-09-029-prompts.md), [T18](docs/ai-evidence/member2_24127079/T18-result.md), [T19](docs/ai-evidence/member2_24127079/T19-result.md) |
| **#030** | 2026-12-11 14:05 – 2026-12-12 23:37 (nhiều đợt) | Claude Code (Opus 5.5) + worker Claude (Sonnet 5.5) và Codex CLI (gpt-6.3-astra, medium) qua Orca | Chạy lại check C01/C02/C07/C08/G05 trên `dev`, đóng #117/#118/#123; approve #229; review độc lập repo/ZIP → issue #232; sửa và merge #228; review #233/#234/#231 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-11-030-prompts.md), [review Claude](docs/ai-evidence/member2_24127079/session-2026-12-11-030-review-claude.md), [review Codex](docs/ai-evidence/member2_24127079/session-2026-12-11-030-review-codex.md) |
| **#031** | 2026-12-12 23:50 – 2026-12-16 21:35 (nhiều đợt) | Claude Code (Opus 5.5) | Approve #231/#236, đóng #232; kiểm hash và CodeBundleCheck gói `a618065`; chụp git log 3 thành viên; sửa báo cáo V2 khớp repo, thêm P.2 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-12-031-prompts.md), [chỗ sửa báo cáo](docs/ai-evidence/member2_24127079/session-2026-12-12-031-report-fixes.md), [ảnh git log](docs/ai-evidence/member2_24127079/session-2026-12-12-031-git/) |
| **#032** | 2026-12-16 22:08 – 2026-12-17 01:21 | Claude Code (Opus 5.5) + Codex CLI (gpt-6.3-astra) | Kiểm hai máy với Khoa (#138); kiểm chéo báo cáo V2 bằng Codex, sửa 11 chỗ, thêm link YouTube; bảng tự đánh giá theo code; lọc/sắp xếp theo email (#239); review #240 | [lịch sử prompt](docs/ai-evidence/member2_24127079/session-2026-12-16-032-prompts.md) |

#### Tóm tắt cách dùng AI và kiểm chứng:
- Prompt, phần AI tạo, phần tự làm và lệnh kiểm chứng của từng phiên ghi đầy đủ trong file nhật ký chi tiết; lịch sử prompt có mốc giờ và spec/kết quả của worker nằm trong `docs/ai-evidence/member2_24127079/`.
- Quy trình: Claude Code điều phối và viết spec; Codex CLI thực thi qua Orca; mọi kết quả được review diff và chạy lại kiểm tra (biên dịch, SQL trên PostgreSQL 16) trước khi mở PR.

#### Bản thân tôi đã nâng cấp được gì nhờ sử dụng AI?
1. **Kiến thức kỹ thuật mới đã lĩnh hội được:**
   - Cách FXML gắn với controller.
   - Phân biệt `visible` và `managed`.
   - `PreparedStatement`.
2. **Kỹ năng đã cải thiện:**
   - Nêu yêu cầu rõ ràng, cụ thể cho AI.
   - Review code và kết quả AI tạo ra.
   - Kiểm tra lại thông tin AI đưa ra trước khi dùng.
   - Dùng Git/PR an toàn hơn.
3. **Giá trị thời gian tiết kiệm được:** Phần giao diện chat (#25, #26) nếu tự làm ước mất khoảng 2-3 ngày; làm cùng AI xong trong một buổi tối.

---

### 4.3. Thành viên 3: Bùi Nguyễn Đăng Khoa - MSSV: 24127421
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member3_24127421_khoa-ai-log.md](docs/ai-logs/member3_24127421_khoa-ai-log.md)

- **Công cụ:** OpenAI Codex trên ứng dụng desktop Windows. Bản ghi đã đối chiếu chưa xác nhận tên và phiên bản model theo từng lượt.
- **Phạm vi hỗ trợ:** Phân tích yêu cầu, dựng và chỉnh JavaFX/FXML/CSS cho Admin #22 và Bạn bè #24, thiết kế và thử SQL nháp miền B #20. Codex cũng hỗ trợ review và bổ sung ERD, từ điển dữ liệu, mô tả màn hình vào báo cáo V1.
- **Phần Khoa trực tiếp thực hiện:** Đối chiếu lại phân công, chọn kiểu dữ liệu sắp xếp và bộ lọc trạng thái, đề xuất quy tắc OWNER, spam và thống kê. Khoa báo đã tự chạy hai script miền B. Các lần kiểm tra JavaFX/PostgreSQL nêu trong review do Codex hỗ trợ chạy.
- **Minh chứng văn bản:** [Prompt và kết quả đến 09/11](docs/ai-evidence/member3_24127421/khoa-ai-evidence-v1-conversation.md), [mốc giờ, prompt và review từ 15–20/11](docs/ai-evidence/member3_24127421/session-2026-11-15-20-prompts.md).
- **Kiến thức và kỹ năng đã tiếp thu:** Khoa hiểu thêm cấu trúc FXML/controller/CSS, sắp xếp theo kiểu dữ liệu, thiết kế khóa và ràng buộc SQL, OWNER, xóa mềm và ý nghĩa thống kê. Kỹ năng cải thiện gồm đối chiếu yêu cầu, kiểm soát phạm vi V1, đánh giá UI, cân nhắc phương án dữ liệu, làm việc theo nhánh/PR và kiểm chứng kết quả AI. Khoa xác nhận bổ sung phần tự đánh giá ngày 20/11/2026. Chi tiết trong nhật ký cá nhân, gồm mức thực hành bước đầu về lập trình và kiểm thử độc lập.

**Bổ sung V2 (02–10/12/2026)**

- **Phạm vi Codex hỗ trợ.** Quyền nhóm, lưu khóa thiết bị, vòng đời khóa nhóm, migration PostgreSQL, kiểm thử giao dịch đồng thời, kiểm gói User/Server/Admin và review PR. Nhật ký ghi phần Codex thực hiện và nguồn đối chiếu theo từng phiên.
- **Tự đánh giá của Khoa.** Em đã tự đọc mã hoặc phần thay đổi trên PR, đối chiếu với yêu cầu của task và xem kết quả kiểm thử liên quan. Em hiểu các phần việc V2 ở mức tổng quát và sẽ ôn thêm sau khi hoàn thành V2 để có thể tự giải thích ví dụ kỹ thuật. Em cũng cải thiện cách sắp xếp công việc theo tiến độ và mức ưu tiên trong ngày, đồng thời phân bổ các lượt sử dụng AI để giảm gián đoạn. [Tự đánh giá V2](docs/ai-evidence/member3_24127421/r06-self-assessment-draft.md)
- **Nghiệm thu.** Codex chạy kiểm độc lập PostgreSQL và ca ba ứng dụng User trên ZIP chính thức, kiểm lại sau khi sửa góp ý và gửi review theo yêu cầu Khoa. [Kết quả review #222](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6278026433)

---

## 6. CÂY THƯ MỤC VÀ MÔ TẢ TỪNG FILE

Cây dưới đây mô tả các file dự án hiện có trong repository. Thư viện JavaFX bên dưới `lib/javafx-sdk-21.0.2/` có nhiều file `.jar` và giấy phép riêng của từng module nên được mô tả theo nhóm.

```text
Group14-ChatSystem/
├── .github/
│   └── workflows/
│       └── ci.yml                         # GitHub Actions: build Maven với Java 21
├── docs/
│   ├── AI_RULES.md                        # Quy tắc ghi nhận và sử dụng AI trong nhóm
│   ├── NAMING_CONVENTIONS.md              # Quy ước đặt tên file, class và nhánh
│   ├── WORKFLOW_GUIDE.md                  # Quy trình phối hợp GitHub Project, Git và tài liệu
│   ├── ai-logs/
│   │   ├── template-ai-log.md              # Mẫu nhật ký AI
│   │   ├── member1_24127014_anh-ai-log.md  # Nhật ký AI của Phạm Nhựt Anh
│   │   ├── member2_24127079_minh-ai-log.md # Nhật ký AI của Nguyễn Tiến Minh
│   │   └── member3_24127421_khoa-ai-log.md # Nhật ký AI của Bùi Nguyễn Đăng Khoa
│   └── ai-evidence/
│       ├── member1_24127014/README.md      # Hướng dẫn/lưu ý minh chứng AI của thành viên 1
│       ├── member2_24127079/README.md      # Hướng dẫn/lưu ý minh chứng AI của thành viên 2
│       └── member3_24127421/README.md      # Hướng dẫn/lưu ý minh chứng AI của thành viên 3
├── lib/
│   ├── javafx-sdk-21.0.2/                  # SDK JavaFX cục bộ: module JAR và giấy phép
│   └── postgresql-42.7.2.jar               # JDBC driver PostgreSQL dùng trong script .bat
├── release/
│   └── config.properties                   # Cấu hình mẫu trong khu vực phát hành
├── script/
│   ├── 01_create_database_postgres.sql      # Tạo schema V1 tích hợp (12 bảng)
│   └── 02_dummy_data_postgres.sql           # Nạp dữ liệu mẫu
├── scripts/
│   ├── compile.bat                         # Biên dịch Java vào bin/ bằng javac và JavaFX cục bộ
│   ├── run-server.bat                      # Chạy socket server
│   ├── run-user.bat                        # Chạy ứng dụng JavaFX phía người dùng
│   ├── run-admin.bat                       # Chạy ứng dụng JavaFX phía quản trị
├── src/
│   └── main/
│       ├── java/com/group14/
│       │   ├── admin/
│       │   │   ├── AdminApp.java            # JavaFX Application của Admin
│       │   │   ├── AdminLauncher.java       # Điểm khởi chạy Admin
│       │   │   └── controllers/
│       │   │       └── AdminDashboardController.java # Controller dashboard Admin
│       │   ├── common/
│       │   │   ├── config/AppConfig.java    # Đọc cấu hình hệ thống
│       │   │   ├── models/User.java         # Model User dùng chung
│       │   │   └── security/TLSUtil.java    # Tạo SSL/TLS socket và nạp keystore
│       │   ├── server/
│       │   │   └── ServerMain.java          # Điểm khởi chạy socket server
│       │   └── user/
│       │       ├── UserApp.java             # JavaFX Application của User
│       │       ├── UserLauncher.java        # Điểm khởi chạy User
│       │       └── controllers/
│       │           └── MainChatController.java # Controller màn hình chat chính
│       └── resources/
│           └── com/group14/
│               ├── admin/
│               │   ├── styles/admin-style.css # CSS riêng cho Admin
│               │   └── views/admin-dashboard.fxml # Bố cục dashboard Admin
│               └── user/
│                   ├── styles/user-style.css # CSS riêng cho User
│                   └── views/main-chat.fxml  # Bố cục màn hình chat chính
├── .gitignore                               # Loại build output, IDE files, log và dữ liệu local
├── config.properties                        # Cấu hình local: server, DB và tích hợp ngoài
├── CONTRIBUTING.md                          # Hướng dẫn nhánh, commit, PR và code review
├── docker-compose.yml                       # PostgreSQL 16 và các script init DB
├── pom.xml                                   # Maven project, Java 21 và dependencies
└── README.md                                 # Giới thiệu, hướng dẫn, cấu trúc và báo cáo nhóm
```

### Thư mục sinh ra khi build hoặc chạy

- `bin/`: class files do `scripts/compile.bat` tạo; bị `.gitignore` bỏ qua.
- `target/`: output Maven, gồm class files và artifact build; bị `.gitignore` bỏ qua.
- `pgdata/`: dữ liệu PostgreSQL local nếu được mount/tạo theo cấu hình; không đưa lên Git.
- `.idea/`, `.vscode/`, `out/`: cấu hình IDE/output cá nhân; không phải mã nguồn nộp.


Review/tích hợp 08/12: AI/Codex hỗ trợ review đúng head209/217/218, chạy kiểm và thêm ca policy/retry; [kết quả thực tế](docs/v2/review-and-integration-2026-12-08.md), [prompt/log/repro](docs/ai-evidence/member1_24127014/review-integration-2026-12-08/). Approve209; request changes217/218 sau FAIL; bản ghép ở lượt review đó có UI215+209, chưa full V2; lượt tiếp216/220/221 xem cập nhật AI phía trên. Sinh viên cần tự đọc hiểu/review và nghiệm thu tay.


## Thực hiện V2 phần Anh — 08/12/2026

Codex hỗ trợ kiểm checklist/source, bổ sung runner live UI opt-in và fixture, CI compile/guard, matrix/handoff/runbook. [Kết quả thực tế](docs/v2/anh-v2-execution-2026-12-08.md). SMTP UI thật đạt và người dùng xác nhận nhận email; Gemini live chưa đạt (probe503/UNAVAILABLE). Fixture40/CodeAUi496/AdminFinal74/ProviderBoundary12/ServerSecret27 PASS theo scope. Giữ log FAIL và provenance, không nhận sinh viên tự kiểm/hiểu bài hoặc full RC. Review nguồn mới217/218/220/221/223 và gate phụ thuộc được ghi trong report/evidence.


Review/ghép theo yêu cầu tiếp08/12: Codex kiểm217/e3b6a79, E2eeDevice59 PASS, mutation khóa cũ FAIL40P01 và R03 fresh/upgrade/rerun/restore001–007 PASS;223 chưa sửa;220/35c4d4a ghép vào222, inventory22 PASS. [Kết quả và giới hạn](docs/v2/package-e2ee-followup-2026-12-08.md). Không nhận full E2EE RC hoặc sinh viên tự nghiệm thu.


Tiếp tục08–09/12: Codex ghép E2EE217/218/221/223, sửa historical signer recovery và multi-HIDE, thêm encrypted membership race23 + packaged crypto full8/restored6, đồng bộ Gson. Device59/Send46/epoch33/G06 thường29/fault6, GroupUi117/DirectUi81/CodeAUi496 và liveUserApp40 đạt theo scopes riêng; CIcc79fa0 xanh4/4. [Kết quả/nguồn/giới hạn](docs/v2/e2ee-integration-progress-2026-12-08.md). Chưa tựapprove222/merge dev hoặc nhận full encrypted UserApp RC; đóng góp/đọc hiểu/nghiệm thu tay do thành viên xác nhận.


### Admin · Tự đánh giá 1.5

[Hướng dẫn cấp mật khẩu qua email](docs/v2/admin-email-password.md) · [Nhật ký Anh #055](docs/ai-logs/Anh-055.md)
