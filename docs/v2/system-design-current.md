# Thiết kế hệ thống theo source tích hợp — 08/12/2026

Đầu vào #136, đối chiếu source222 sau merge8ebf847 và fixbc47212/Gson909f852. Runtime E2EE đã ghép và kiểm source/UI; full RC tự động cùng ZIP/live RC46 đã đạt09/12, còn reviewer độc lập/kiểm chéo và hồ sơ. Các trạng thái legacy07/12 bên dưới được hiểu theo baseline khi ghi, xem kết quả hiện hành trong e2ee-integration-progress-2026-12-08.md.

## Phân tầng và runtime

```mermaid
flowchart LR
    U[UserApp / AuthWorkspace / SocialPane / LiveDirectPane / LlmComposer]
    A[AdminApp / LiveAdminWorkspace]
    C[Typed client services / AccountClient]
    T[ClientTransport]
    N[ChatServer / ClientHandler / Dispatcher]
    S[Account / Social / Group / Chat / LLM services]
    D[DAO / JdbcDatabase]
    P[(PostgreSQL 16)]
    R[SessionRegistry / PresencePublisher]
    M[SMTP STARTTLS]
    G[Gemini HTTPS]
    U --> GC[GroupChatCrypto / DeviceKeys / fingerprint OOB]
    GC --> KS[DeviceKeyStore PKCS12 cục bộ]
    U --> C
    A --> C
    C --> T
    T <-->|TLS request / response / event| N
    N --> S
    S --> D --> P
    N <--> R
    S --> M
    S --> G
```

UI cập nhật trên JavaFX Application Thread; AccountClient kết nối/request bất đồng bộ và callbacks UI qua `Platform.runLater`. ServerMain dùng cùng `createDispatcher` cho ứng dụng và các runner tích hợp; chỉ dependency ngoài SMTP/LLM được thay bằng double trong bộ kiểm local. Backend không cần JavaFX; ArchitectureCheck kiểm bytecode và fixture âm.

## Quan hệ lớp chính

```mermaid
classDiagram
    UserApp --> AccountClient
    AuthWorkspace --> AccountClient
    SocialPane --> SocialClient
    LiveDirectPane --> ChatClient
    LlmComposer --> LlmClient
    SocialClient --> AccountClient
    ChatClient --> AccountClient
    LlmClient --> AccountClient
    AccountClient --> ClientTransport
    ServerMain --> ChatServer
    ServerMain --> Dispatcher
    Dispatcher --> SessionRegistry
    LlmHandlers --> LlmService
    LlmService --> LlmContextDao
    LlmService --> LlmProvider
    GeminiProvider ..|> LlmProvider
    PasswordResetService --> PasswordResetDao
    PasswordResetService --> ResetMailer
    SmtpResetMailer ..|> ResetMailer
    LlmService --> JdbcDatabase
    PasswordResetService --> JdbcDatabase
```

Các lớp DAO quản lý Statement/ResultSet; `JdbcDatabase.inTransaction` quản lý Connection, commit, rollback và giữ lỗi rollback dưới suppressed exception. Không dùng chung một Connection đồng thời cho nhiều handler. Quy tắc khóa liên miền là users theo ID → chat_groups → conversations → conversation_participants; từng phép biến đổi phải giữ khóa đến commit, không chỉ kiểm trước rồi thả.

## Gửi tin thường

```mermaid
sequenceDiagram
    participant UI as LiveDirectPane
    participant Client as AccountClient/Transport
    participant Server as Dispatcher/MessageHandlers
    participant Service as SendMessageService
    participant DB as PostgreSQL
    participant Peer as Peer client
    UI->>Client: SEND(conversationId, clientMessageId, content)
    Client->>Server: TLS requestId/action/payload
    Server->>Service: actor và authVersion từ session
    Service->>DB: BEGIN; lock; kiểm trạng thái/quyền/membership
    Service->>DB: INSERT hoặc tìm bản gửi cùng nonce
    DB-->>Service: COMMIT
    Service-->>Server: message đã commit
    Server-->>Client: response
    Server-->>Peer: MESSAGE.CREATED tới phiên có quyền
    Client-->>UI: gộp theo messageId/clientMessageId
```

Response và event có thể đến khác thứ tự. UI không giả định gửi thành công chỉ vì đã bấm nút; giữ nonce và draft khi chưa xác nhận. GROUP thường có đường gửi tích hợp; encrypted dùng KeyClient/GroupChatCrypto, thiếu khóa hợp lệ vẫn chặn gửi plaintext và LLM.

## LLM và bảo vệ bản nháp

```mermaid
sequenceDiagram
    participant UI as LlmComposer
    participant Server as LlmService
    participant DB as PostgreSQL
    participant Provider as GeminiProvider
    UI->>Server: tải context hiển thị được
    Server->>DB: kiểm session/quyền/mode; visible_messages
    Server-->>UI: preview
    UI->>UI: người dùng xác nhận chia sẻ
    UI->>Server: rewrite/suggest + contextMessageIds
    Server->>DB: kiểm quyền và context trong transaction
    Server->>Provider: HTTPS, ngoài transaction
    Provider-->>Server: kết quả hoặc lỗi
    Server->>DB: kiểm lại session/quyền/mode/context
    Server-->>UI: trả gợi ý nếu vẫn hợp lệ
    UI->>UI: chỉ áp khi revision/view/session còn đúng
```

Hội thoại encrypted bị từ chối trước provider. Chỉ các message được chọn và vẫn còn hiển thị mới được đưa vào prompt; không giữ JDBC transaction khi đợi provider. Gợi ý không tự gửi tin. SMTP reset cũng tách thời gian gửi email khỏi khóa DB: mật khẩu A còn hoạt động, B chỉ là hash chờ, kích hoạt B trong hạn mới đổi password/version.

## Dữ liệu và migration hiện hành

Các bảng chính: users/logins; friendships/user_blocks; chat_groups/group_members; conversations/conversation_participants; messages/message_hidden; app_open_events/spam_reports; password_reset_pending và group_history_intervals.

```mermaid
erDiagram
    users |o--o{ logins : authenticates
    users ||--o{ friendships : participates
    users ||--o{ user_blocks : blocks
    users ||--o{ group_members : joins
    chat_groups ||--o{ group_members : contains
    chat_groups |o--o| conversations : backs_group_chat
    conversations ||--o{ conversation_participants : contains
    users ||--o{ conversation_participants : participates
    conversations ||--o{ messages : stores
    users ||--o{ messages : sends
    users ||--o{ message_hidden : hides
    messages ||--o{ message_hidden : hidden_for
    conversations ||--o{ group_history_intervals : visibility
    users ||--o{ group_history_intervals : authorized_intervals
    users ||--o| password_reset_pending : pending_reset
```

Sơ đồ lược bỏ một số FK/cột để đọc báo cáo; schema SQL và migrations là nguồn canonical. Logins có thể giữ user_id NULL sau xử lý tài khoản, nên sơ đồ không thay thế kiểm ràng buộc chi tiết.

- `001_auth_version.sql`: phiên và trạng thái tài khoản.
- `002_message_client_id.sql`: client nonce/chống gửi trùng và phần chat liên quan.
- `003_group_key_epochs.sql`: schema epoch/envelope, chưa chứng nhận runtime E2EE.
- `004_password_reset_pending.sql`: mật khẩu chờ và điều kiện vô hiệu hóa.
- `005_group_history_intervals.sql`: nhiều khoảng lịch sử từng được phép thấy khi rời/vào lại nhóm.

`visible_messages` là predicate chung cho history/search/context. CLEAR/HIDE là trạng thái riêng từng người. Migration 005 không tái tạo được khoảng quyền cũ đã bị ghi đè trước khi có migration. DDL/backup/restore và ledger: [release-database.md](release-database.md).

## Giới hạn cần ghi trong báo cáo

TLS bảo vệ đường truyền không đồng nghĩa E2EE. Có schema/key primitive không đồng nghĩa chat mã hóa hoạt động đầu cuối. Kiểm mail/provider bằng double không chứng nhận thư tới inbox hoặc Gemini hoạt động. Các sơ đồ không thay review độc lập, nghiệm thu ZIP cuối hoặc xác nhận đóng góp của từng thành viên.


## Luồng E2EE đã tích hợp

User mở kho khóa riêng → đăng ký device → xác minh fingerprint qua kênh độc lập → OWNER PREPARE/PUBLISH epoch → recipient MINE/verify/unwrap → client AES-GCM seal → server kiểm membership/device/epoch/counter và chỉ lưu ciphertext → recipient decrypt tại client. Historical signer chỉ được liệt kê từ envelope mà MINE đã cấp quyền cho active device; không mở rộng DEVICES.LIST hoặc tự tin fingerprint server. Tin từng có quyền thấy được phục hồi sau rejoin/reopen, khoảng vắng vẫn ẩn. Thay membership/OWNER retire epoch và chờ cấp khóa mới.

006 bổ sung lifecycle/retirement;007 bổ sung sender_device_id và messages_sent. MINE đọc actor/group bằng shared lock tương thích FK key-share; writer giữ khóa ghi. SEND giữ permission guards trước duplicate lookup, insert mới kiểm mode/epoch và quota trong transaction. [Contract hiện thực](e2ee-server-contract.md),[source/UI evidence](e2ee-integration-progress-2026-12-08.md).
