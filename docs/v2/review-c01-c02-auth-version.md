# C01/C02 — rà soát source về bằng chứng phiên

Phạm vi04/12/2026: đọc source C02 PR153 tại ebdac42144cb19569dfd2f1200aefda19a9ec694 và các lớp C01 trong cùng ref. Đây là đánh giá tĩnh và kế hoạch giảm nguy cơ; không phải xác nhận sự cố runtime, dữ liệu bị truy cập hoặc thao tác trái quyền đã xảy ra. Theo yêu cầu Anh, không kiểm hoặc tái hiện race phiên cũ.

## Dữ kiện trong source

- MessageHandlers gọi SendMessageService.send bằng actorId/conversationId/clientMessageId/content, không truyền authVersion của socket vào service.
- SendMessageService khóa users và kiểm ACTIVE/deleted/block trước INSERT; phép kiểm này không đối chiếu proof version đã qua guard của Dispatcher. Nhánh trả kết quả clientMessageId đã có nằm trước bước khóa users.
- ConversationService.openDirect nhận actorId/targetId, kiểm available sau khóa, không nhận authVersion của phiên.

Các dữ kiện trên là cơ sở yêu cầu làm rõ và củng cố ranh giới quyền trong transaction. Chúng không được chuyển thành lời khẳng định đã tái hiện, đã có request thành công bằng phiên cũ hoặc đã có người dùng bị ảnh hưởng.

## Kế hoạch sửa được đề xuất

1. Handler truyền actorId/authVersion/role dưới dạng giá trị thuần; service kiểm với trạng thái DB hiện hành trong transaction, trước thao tác được bảo vệ và trước trả nội dung của request trùng.
2. Bằng chứng không còn khớp trả SESSION_REVOKED; handler dọn phiên/subscription cũ. Thu hồi proof cũ hơn version đã commit, giữ đăng nhập mới hợp lệ; không truyền ClientConnection/SessionRegistry vào service.
3. Khoanh thao tác gửi, mở DIRECT, ACK và đọc/tìm lịch sử theo quyền. Lịch sử giữ predicate participant/visibility; không xóa dữ liệu để xử lý phiên.
4. Block cấm mở/gửi mới nhưng giữ lịch sử cũ được phép xem. Sau xác thực lại, request đã commit dùng cùng clientMessageId để nhận kết quả, không tạo thêm tin/event. Unblock không khôi phục quan hệ bạn bè.
5. Ghi nhận cho nhóm: source/PR/phạm vi hành động, biện pháp dự kiến, người phụ trách và điều kiện khôi phục; tách dữ kiện với phần chưa xác nhận, không ghi bí mật hoặc timestamp suy từ commit.

BlockChatCheck chỉ kiểm nghiệp vụ block/chat, lịch sử và idempotency với phiên đang hợp lệ. Kết quả này không chứng nhận toàn bộ C01/C02 hoặc nguy cơ phiên cũ. Không có chế độ probe xác thực trong bộ kiểm của PR S03. Merge dev/main cần Anh xác nhận riêng.
