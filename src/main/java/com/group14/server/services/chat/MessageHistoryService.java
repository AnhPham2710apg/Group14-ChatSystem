package com.group14.server.services.chat;

import com.group14.server.dao.MessageDao;
import com.group14.server.dao.MessageDao.Cursors;
import com.group14.server.dao.MessageDao.Message;
import com.group14.server.dao.UserDao;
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
    public Page list(int actor, long version, long conversationId, Long before, Long after, Integer pageSize)
            throws SQLException, ConversationException {
        if (before != null && after != null) {
            throw new ConversationException("VALIDATION_ERROR", "Chỉ dùng một trong beforeMessageId và afterMessageId.");
        }
        int size = pageSize(pageSize);
        try { return database.inTransaction(c -> {
            ChatAccess.require(c,actor,version);
            requireParticipant(c, conversationId, actor);
            List<Message> rows = messages.page(c, actor, conversationId, before == null ? Long.MAX_VALUE : before, after, size + 1);
            boolean more = rows.size() > size;
            if (!more) return new Page(rows, false, null);
            // Hang thua nam o phia xa cursor: dau danh sach khi lui ve truoc, cuoi danh sach khi tien ve sau.
            List<Message> items = after == null ? rows.subList(1, rows.size()) : rows.subList(0, size);
            long cursor = after == null ? items.get(0).messageId() : items.get(items.size() - 1).messageId();
            return new Page(List.copyOf(items), true, cursor);
        }); } catch(Wrapped w) { throw w.failure; }
    }

    /** ACK giao (read=false) hoac doc (read=true). Chi tang; ACK lai hoac ACK tin cu tra con tro hien tai. */
    public Cursors ack(int actor, long version, long conversationId, long messageId, boolean read)
            throws SQLException, ConversationException {
        try {
            return database.inTransaction(c -> { ChatAccess.require(c,actor,version); return messages.ack(c, actor, conversationId, messageId, read)
                    .orElseThrow(() -> new Wrapped(new ConversationException("NOT_FOUND", "Không tìm thấy tin nhắn."))); });
        } catch (Wrapped w) {
            throw w.failure;
        }
    }

    /**
     * C05 (#115): an tin chi phia actor. Mot ID sai (hoi thoai khac, ngoai quyen) thi tu choi ca yeu cau,
     * khong an mot phan. An lai tin da an la retry hop le.
     */
    public List<Long> hide(int actor, long version, long conversationId, List<Long> messageIds) throws SQLException, ConversationException {
        if (messageIds.isEmpty() || messageIds.size() > MAX_PAGE || new java.util.HashSet<>(messageIds).size() != messageIds.size()) {
            throw new ConversationException("VALIDATION_ERROR", "messageIds phải có 1 đến " + MAX_PAGE + " ID không trùng.");
        }
        Long[] ids = messageIds.toArray(Long[]::new);
        try {
            database.inTransaction(c -> {
                ChatAccess.require(c,actor,version);
                if (messages.countHideable(c, actor, conversationId, ids) != ids.length) {
                    throw new Wrapped(new ConversationException("NOT_FOUND", "Không tìm thấy tin nhắn."));
                }
                messages.hide(c, actor, ids);
                return null;
            });
        } catch (Wrapped w) {
            throw w.failure;
        }
        return List.copyOf(messageIds);
    }

    /** C05: xoa lich su phia actor toi moc chi dinh hoac toi tin moi nhat actor con thay. */
    public long clear(int actor, long version, long conversationId, Long throughMessageId) throws SQLException, ConversationException {
        try {
            return database.inTransaction(c -> {
                // Send locks this account before assigning a message ID, even when the peer sends it.
                if (throughMessageId == null) new UserDao().lockProfile(c, actor, true);
                ChatAccess.require(c,actor,version);
                if (throughMessageId == null) {
                    return messages.clearCurrent(c, actor, conversationId)
                            .orElseThrow(() -> new Wrapped(new ConversationException("NOT_FOUND", "Không tìm thấy hội thoại.")));
                }
                return messages.clear(c, actor, conversationId, throughMessageId)
                        .orElseThrow(() -> new Wrapped(new ConversationException("NOT_FOUND", "Không tìm thấy tin nhắn.")));
            });
        } catch (Wrapped w) {
            throw w.failure;
        }
    }

    public static final int MAX_QUERY = 200;

    public record SearchPage(List<MessageDao.Hit> items, boolean hasMore, Long nextCursor) {}

    /** C06 (#116): tim mot hoac moi hoi thoai actor co quyen. cursor = messageId cua ket qua cuoi trang truoc. */
    public SearchPage search(int actor, long version, String query, Long conversationId, Long cursor, Integer pageSize)
            throws SQLException, ConversationException {
        String q = query == null ? "" : query.strip();
        if (q.isEmpty() || q.indexOf('\0') >= 0 || q.codePointCount(0, q.length()) > MAX_QUERY) {
            throw new ConversationException("VALIDATION_ERROR", "Từ khóa phải có 1 đến " + MAX_QUERY + " ký tự.");
        }
        int size = pageSize(pageSize);
        try { return database.inTransaction(c -> {
            ChatAccess.require(c,actor,version);
            if (conversationId != null) requireParticipant(c, conversationId, actor);
            var rows = messages.search(c, actor, q, conversationId, cursor == null ? Long.MAX_VALUE : cursor, size + 1);
            boolean more = rows.size() > size;
            var items = more ? rows.subList(0, size) : rows;
            return new SearchPage(List.copyOf(items), more, more ? items.get(size - 1).messageId() : null);
        }); } catch(Wrapped w) { throw w.failure; }
    }

    /** Doan quanh tin dich, tang dan. olderCursor/newerCursor dung lam beforeMessageId/afterMessageId cho LIST. */
    public record Around(List<Message> items, Long olderCursor, Long newerCursor) {}

    /**
     * C06: nap doan chua messageId de cuon toi va highlight. Khoang (size-1)/2 tin cu hon, phan con lai moi hon.
     * ponytail: khong bu phia thieu (gan dau/cuoi hoi thoai thi doan ngan hon size); client tai them bang LIST.
     */
    public Around around(int actor, long version, long conversationId, long messageId, Integer pageSize)
            throws SQLException, ConversationException {
        int size = pageSize(pageSize);
        int olderCount = (size - 1) / 2;
        int newerCount = size - 1 - olderCount;
        try { return database.inTransaction(c -> {
            ChatAccess.require(c,actor,version);
            // Trang tien tu messageId-1: phan tu dau phai la chinh tin dich neu actor con thay no.
            List<Message> fromTarget = messages.page(c, actor, conversationId, 0, messageId - 1, newerCount + 2);
            if (fromTarget.isEmpty() || fromTarget.get(0).messageId() != messageId) {
                throw new Wrapped(new ConversationException("NOT_FOUND", "Không tìm thấy tin nhắn."));
            }
            List<Message> older = messages.page(c, actor, conversationId, messageId, null, olderCount + 1);
            boolean moreOlder = older.size() > olderCount;
            boolean moreNewer = fromTarget.size() > newerCount + 1;
            List<Message> items = new java.util.ArrayList<>(moreOlder ? older.subList(1, older.size()) : older);
            items.addAll(moreNewer ? fromTarget.subList(0, newerCount + 1) : fromTarget);
            return new Around(List.copyOf(items), moreOlder ? items.get(0).messageId() : null,
                    moreNewer ? items.get(items.size() - 1).messageId() : null);
        }); } catch(Wrapped w) { throw w.failure; }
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
            throws SQLException {
        if (!messages.isParticipant(c, conversationId, actor)) {
            throw new Wrapped(new ConversationException("NOT_FOUND", "Không tìm thấy hội thoại."));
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
