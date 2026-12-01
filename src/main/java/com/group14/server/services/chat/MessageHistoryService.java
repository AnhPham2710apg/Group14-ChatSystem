package com.group14.server.services.chat;

import com.group14.server.dao.MessageDao;
import com.group14.server.dao.MessageDao.Cursors;
import com.group14.server.dao.MessageDao.Message;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.chat.ConversationService.ConversationException;
import java.sql.SQLException;
import java.util.List;

/**
 * Lich su tin cua actor (C04 #114). Moi truy van di qua visible_messages: cung predicate voi danh sach hoi thoai
 * va tim kiem, nen tin an/da xoa lich su/ngoai ranh gioi khong lot ra.
 */
public final class MessageHistoryService {
    public static final int DEFAULT_PAGE = 50;
    public static final int MAX_PAGE = 100;

    /** items tang dan theo messageId. nextCursor: messageId de goi tiep cung chieu, null khi het. */
    public record Page(List<Message> items, boolean hasMore, Long nextCursor) {}

    private final JdbcDatabase database;
    private final MessageDao messages = new MessageDao();

    public MessageHistoryService(JdbcDatabase database) {
        this.database = database;
    }

    /** before/after toi da mot; ca hai null = trang moi nhat. after dung cho dong bo sau khi offline. */
    public Page list(int actor, long conversationId, Long before, Long after, Integer pageSize)
            throws SQLException, ConversationException {
        if (before != null && after != null) {
            throw new ConversationException("VALIDATION_ERROR", "Chỉ dùng một trong beforeMessageId và afterMessageId.");
        }
        int size = pageSize(pageSize);
        try (var c = database.openConnection()) {
            requireParticipant(c, conversationId, actor);
            List<Message> rows = messages.page(c, actor, conversationId, before == null ? Long.MAX_VALUE : before, after, size + 1);
            boolean more = rows.size() > size;
            if (!more) return new Page(rows, false, null);
            // Hang thua nam o phia xa cursor: dau danh sach khi lui ve truoc, cuoi danh sach khi tien ve sau.
            List<Message> items = after == null ? rows.subList(1, rows.size()) : rows.subList(0, size);
            long cursor = after == null ? items.get(0).messageId() : items.get(items.size() - 1).messageId();
            return new Page(List.copyOf(items), true, cursor);
        }
    }

    /** ACK giao (read=false) hoac doc (read=true). Chi tang; ACK lai hoac ACK tin cu tra con tro hien tai. */
    public Cursors ack(int actor, long conversationId, long messageId, boolean read)
            throws SQLException, ConversationException {
        try {
            return database.inTransaction(c -> messages.ack(c, actor, conversationId, messageId, read)
                    .orElseThrow(() -> new Wrapped(new ConversationException("NOT_FOUND", "Không tìm thấy tin nhắn."))));
        } catch (Wrapped w) {
            throw w.failure;
        }
    }

    public List<Integer> currentParticipants(long conversationId) throws SQLException {
        try (var c = database.openConnection()) {
            return messages.currentParticipants(c, conversationId);
        }
    }

    static int pageSize(Integer pageSize) throws ConversationException {
        int size = pageSize == null ? DEFAULT_PAGE : pageSize;
        if (size < 1 || size > MAX_PAGE) {
            throw new ConversationException("VALIDATION_ERROR", "pageSize phải từ 1 đến " + MAX_PAGE + ".");
        }
        return size;
    }

    private void requireParticipant(java.sql.Connection c, long conversationId, int actor)
            throws SQLException, ConversationException {
        if (!messages.isParticipant(c, conversationId, actor)) {
            throw new ConversationException("NOT_FOUND", "Không tìm thấy hội thoại.");
        }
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
