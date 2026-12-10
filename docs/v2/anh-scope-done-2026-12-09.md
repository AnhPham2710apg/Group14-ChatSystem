# Chốt phạm vi L03 và tiếp tục task Anh — 09/12/2026

## #131/L03 đủ Done theo phạm vi composer

Đối chiếu tiêu chí gốc, #131 là nối LLM vào composer, loading/cancel, giữ draft/callback cũ và tuân quy tắc E04. Task này có đủ bằng chứng để chốt bàn giao riêng; không cần chờ approval toàn PR222 hoặc hồ sơ nhóm. Không đóng #129/#130/#117/#128/#16 hoặc các task nghiệm thu tổng theo #131.

| Tiêu chí #131 | Bằng chứng và giới hạn |
|---|---|
| Nút/loading/cancel và không áp callback cũ | Khoa test độc lập CompletionUi46 trên a6a9642; source LlmComposer/LlmClient/UserApp/AccountClient/ClientTransport có Git blob giống candidate4dcd711. [Review Khoa](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6242290489) là COMMENTED, không đổi thành APPROVED head mới |
| Thiết kế AI/consent | Minh [APPROVED fb7e13f ở215](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/215#pullrequestreview-6238971143) và xác nhận hướng icon opt-in/đồng ý mỗi lần, thay hướng212. Phần card216 kế tiếp có final blob ebe01790… giống a6a9642/4dcd711; review approval215 không bị gọi là approval mọi delta mới |
| Request chậm/sửa draft/đổi chat/hủy/lỗi/đóng account | [135 assertions/5 ca âm từ User ZIP](llm-composer-rc-2026-12-09.md), default fixture46; actual future/PING/FX fence, không đoán callback bằng sleep. Một User JVM, không nhận là nhiều User process |
| E04 và ngữ cảnh | Quyết định đã ghi trong code-a-handoff: AI tắt cho nhóm mã hóa, không gửi plaintext/key để mở AI. Minh ghi hội thoại mã hóa không gọi AI; contract server do Khoa bàn giao giữ cùng quy tắc. E2EE pair RC kiểm AI disabled trên encrypted DTO thật; LlmService kiểm actor/visibility/mode trước và sau provider, source không đổi từ a6a9642. Đầu vào L02/C07/E04 có trong candidate, không suy task cha E04 hoặc toàn bộ crypto đã Done |
| Apply/no SEND và dịch vụ thật | Live RC46 trên đúng User/Server ZIP đã kiểm consent/cancel/rewrite/suggest/Apply/no SEND, reset/inbox có phép và xác nhận riêng. Không gọi thêm live để đóng L03 |
| Phân tầng/server quyền/Git-AI | Composer → typed LlmClient → server LlmService; source và CI4dcd711 SUCCESS4/4, CompletionCheck79/auth/privacy regression, source blobs và ảnh/log/provenance được dẫn. Các backend task129/130 vẫn giữ review riêng |

UserWorkspace chỉ thêm connectKeys trong đường nhóm so với a6a9642; connectLlm/setLiveConversation không đổi. LiveDirectPane/crypto đã thay đổi ở chuỗi E2EE: Khoa đã đọc delta b6a9bd5, scope review và packaged encrypted guard được ghi riêng; không gọi review UI cũ là approval toàn E2EE. Task131 được chốt **Done theo L03**, không phải toàn bộ RC/PR222 được duyệt. Các bước gốc của131 tick đủ và parent16 chỉ tick child131, giữ parent mở.

## Các task backend còn review riêng

Đã đối chiếu và tick phần triển khai/ca chức năng có bằng chứng cho #88/#93/#94/#99/#100/#101/#102/#129/#130. Jdbc23, Registration97, Auth100/Network171, Revocation81/UI38, Directory169, Friendship138, Block110 và Completion79 là các lượt source đã ghi trong [báo cáo Anh](anh-completion-status.md), không nhận là vừa chạy lại. Artifact account53/social103/history156/AI46-135 bổ sung UI/role scope. Review UI không tự chứng nhận toàn bộ backend/DAO/concurrency; các task này vẫn In Review.

#87 cần cả ba duyệt contract; #188 có contract/base/file ownership và evidence để tick bàn giao tài liệu, còn review riêng. #133/#135/#202/#205 bàn giao In Review sau khi hoàn tất phần code/kiểm của Anh, vẫn cần reviewer/kiểm chéo độc lập đúng scope; Khoa còn203, Minh chưa review222. Theo chỉ đạo mới, #136 và báo cáo/video/tự đánh giá/slide để sau code, không chặn Done các task code. Không điền thay hoặc nhận đã hoàn thành hồ sơ.

[Review/source blob/metadata](../ai-evidence/member1_24127014/anh-scope-native-2026-12-09/) · [Checklist Final V2](final-v2-checklist.md). Trạng thái chi tiết Anh sau cập nhật: **7 Done /18 In Review /2 In progress** trong27 task; Done95/103/131/189/190/193/194. Hai In progress là điều phối186 và báo cáo136 đã được hoãn/P2; không dùng số task làm phần trăm57 chức năng.
