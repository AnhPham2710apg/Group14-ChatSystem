package com.group14.server.services.chat;

import com.group14.common.protocol.EncryptedContent;
import com.group14.server.dao.ConversationDao;
import com.group14.server.dao.GroupEpochDao;
import com.group14.server.dao.MessageDao;
import com.group14.server.dao.MessageDao.Message;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.chat.ConversationService.ConversationException;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * C02 (#112): gui tin DIRECT. Actor lay tu session. Mot transaction: khoa hai user (FOR SHARE, ID tang dan),
 * kiem trang thai + block, INSERT. Khoa giu toi commit nen block_user khong chen giua kiem va INSERT.
 * Gui lai cung clientMessageId tra tin da luu, khong tao ban thu hai.
 */
public final class SendMessageService {
    /** ponytail: gioi han tu dat, contract chua chot; doi khi nhom thong nhat. */
    public static final int MAX_CONTENT = 4000;

    /** created=false: tin da luu tu lan gui truoc (client gui lai sau khi mat phan hoi). */
    public record Sent(Message message, boolean created) {}

    private final JdbcDatabase database;
    private final ConversationDao conversations = new ConversationDao();
    private final MessageDao messages = new MessageDao();
    private final GroupEpochDao epochs = new GroupEpochDao();
    private final com.group14.server.dao.GroupMessageDao groupMessages=new com.group14.server.dao.GroupMessageDao();
    private final com.group14.server.dao.GroupDao groups=new com.group14.server.dao.GroupDao();

    public SendMessageService(JdbcDatabase database) {
        this.database = database;
    }

    public Sent send(int actor, long version, long conversationId, UUID clientMessageId, String content,
                     EncryptedContent encrypted)
            throws SQLException, ConversationException {
        if ((content == null) == (encrypted == null)
                || (content != null && (content.isBlank() || content.indexOf('\0') >= 0))) {
            throw new ConversationException("VALIDATION_ERROR", "Nội dung tin nhắn không hợp lệ.");
        }
        if (content != null && content.codePointCount(0, content.length()) > MAX_CONTENT) {
            throw new ConversationException("VALIDATION_ERROR", "Tin nhắn dài quá " + MAX_CONTENT + " ký tự.");
        }
        for(int attempt=1;;attempt++)try {
            return database.inTransaction(c -> {
                var target = messages.findTarget(c, conversationId, actor)
                        .orElseThrow(() -> fail("NOT_FOUND", "Không tìm thấy hội thoại."));
                if (!"DIRECT".equals(target.type())) {
                    if(!"GROUP".equals(target.type()))throw fail("VALIDATION_ERROR","Loại hội thoại không hợp lệ.");
                    return groupSend(c, actor, version, conversationId, clientMessageId, content, encrypted);
                }
                if (encrypted != null) {
                    throw fail("VALIDATION_ERROR", "Tin mã hóa chỉ được hỗ trợ trong hội thoại nhóm.");
                }
                int peer = target.userLowId() == actor ? target.userHighId() : target.userLowId();
                var accounts = conversations.lockPair(c, target.userLowId(), target.userHighId());
                ChatAccess.requirePair(accounts,actor,version);
                // Gui lai: tin da commit thi tra lai, ke ca khi sau do bi chan (khong lap side effect).
                var existing = messages.findByClientId(c, actor, clientMessageId);
                if (existing.isPresent()) {
                    return duplicate(existing.get(), conversationId);
                }

                if (accounts.size() != 2 || !accounts.stream().allMatch(ConversationDao.Account::available)
                        || conversations.blockedEitherWay(c, actor, peer)) {
                    throw fail("FORBIDDEN", "Không thể trò chuyện với người dùng này.");
                }
                var inserted = messages.insert(c, conversationId, actor, clientMessageId, content, null);
                if (inserted.isPresent()) {
                    // Tin dau: nguoi nhan chua mo thi thanh participant cung transaction (review #149 diem 2).
                    conversations.insertParticipant(c, conversationId, peer);
                    return new Sent(inserted.get(), true);
                }
                // Lan gui lai song song vua commit cung clientMessageId.
                Message other = messages.findByClientId(c, actor, clientMessageId)
                        .orElseThrow(() -> new SQLException("Message vanished after conflict."));
                return duplicate(other, conversationId);
            });
        } catch (Wrapped w) {
            throw w.failure;
        } catch(SQLException e){
            if(attempt>=3||!List.of("40001","40P01").contains(java.util.Objects.toString(e.getSQLState(),"")))throw e;
        }
    }

    private Sent groupSend(java.sql.Connection c, int actor, long version, long conversation, UUID nonce,
                           String text, EncryptedContent encrypted) throws SQLException {
        Integer group=groupMessages.groupId(c,conversation);if(group==null)throw fail("NOT_FOUND","Không tìm thấy nhóm.");
        var ids=groupMessages.users(c,group,actor);var accounts=groups.lockAccounts(c,ids);
        var self=accounts.get(actor);if(self==null||!self.available()||self.authVersion()!=version)throw new ChatAccess.Denied();
        if(!groupMessages.lockGroup(c,group))throw fail("NOT_FOUND","Không tìm thấy nhóm.");
        if(!ids.containsAll(groupMessages.users(c,group,actor)))throw new SQLException("Membership lock set changed","40001");
        var state=groupMessages.lockConversation(c,conversation,group,actor);
        if(state==null||!state.member()||!state.participant())throw fail("FORBIDDEN","Bạn không còn quyền gửi tin trong nhóm.");
        if(state.closed()||!state.ownerActive())throw fail("FORBIDDEN","Nhóm đang đóng hoặc chủ nhóm không khả dụng.");
        // A committed retry returns the stored message even if the owner changed the mode since.
        var existing = messages.findByClientId(c, actor, nonce);
        if (existing.isPresent()) return duplicate(existing.get(), conversation);
        if (state.encrypted() != (encrypted != null)) {
            throw fail("CONFLICT", state.encrypted() ? "Nhóm này yêu cầu tin mã hóa." : "Nhóm này chỉ nhận tin thường.");
        }
        if (encrypted != null) {
            // The group SHARE lock already protects epoch and membership state. Do not upgrade it.
            var sender = new GroupEpochDao.Recipient(actor, encrypted.senderDeviceId());
            if (!epochs.canSend(c, group, encrypted.keyVersion(), sender)) {
                throw fail("CONFLICT", "Cần khóa nhóm hiện tại trước khi gửi tin.");
            }
            if (!epochs.countMessage(c, group, encrypted.keyVersion())) {
                // A retry may have committed the last available slot while this UPDATE waited.
                existing = messages.findByClientId(c, actor, nonce);
                if (existing.isPresent()) return duplicate(existing.get(), conversation);
                throw fail("CONFLICT", "Khóa nhóm đã dùng hết, chủ nhóm cần đổi khóa.");
            }
        }
        var inserted = messages.insert(c, conversation, actor, nonce, text, encrypted);
        if (inserted.isPresent()) return new Sent(inserted.get(), true);
        if (encrypted != null) {
            // Restart the transaction to roll back the increment after losing the unique insert race.
            throw new SQLException("Concurrent encrypted message retry", "40001");
        }
        return duplicate(messages.findByClientId(c,actor,nonce).orElseThrow(()->new SQLException("Committed retry disappeared")),conversation);
    }

    /** Doc sau commit: participant con thay tin, nhan MESSAGE.CREATED. */
    public List<Integer> recipients(Message message) throws SQLException {
        try (var c = database.openConnection()) {
            return messages.viewers(c, message.conversationId(), message.messageId());
        }
    }

    private static Sent duplicate(Message message, long conversationId) {
        if (message.conversationId() != conversationId) {
            throw fail("CONFLICT", "clientMessageId đã dùng cho hội thoại khác.");
        }
        return new Sent(message, false);
    }

    private static Wrapped fail(String code, String message) {
        return new Wrapped(new ConversationException(code, message));
    }

    /** SqlWork chi nem SQLException: boc loi nghiep vu de transaction rollback roi mo ra o ngoai. */
    private static final class Wrapped extends RuntimeException {
        final ConversationException failure;

        Wrapped(ConversationException failure) {
            super(failure.getMessage(), null, false, false);
            this.failure = failure;
        }
    }
}
