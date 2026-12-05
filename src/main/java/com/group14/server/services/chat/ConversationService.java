package com.group14.server.services.chat;

import com.group14.server.dao.ConversationDao;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.SQLException;
import java.util.List;

/** C01 (#111): danh sach hoi thoai va mo DIRECT duy nhat theo cap. Actor luon lay tu session. */
public final class ConversationService {
    public static final int DEFAULT_PAGE = 50;
    public static final int MAX_PAGE = 100;

    /** Loi nghiep vu co ma contract (NOT_FOUND, FORBIDDEN, VALIDATION_ERROR). */
    public static final class ConversationException extends Exception {
        private final String code;

        public ConversationException(String code, String message) {
            super(message);
            this.code = code;
        }

        public String code() {
            return code;
        }
    }

    /** nextCursor null khi het trang. */
    public record Page(List<ConversationDao.Summary> items, boolean hasMore, String nextCursor) {}

    private final JdbcDatabase database;
    private final ConversationDao conversations = new ConversationDao();

    public ConversationService(JdbcDatabase database) {
        this.database = database;
    }

    /**
     * Tra conversation DIRECT cua (actor, target), tao neu chua co. Hai phia mo dong thoi van ra
     * mot conversation: UNIQUE(user_low_id,user_high_id) + ON CONFLICT, ban thua doc lai ban da commit.
     */
    public long openDirect(int actor, long version, int target) throws SQLException, ConversationException {
        if (target <= 0) {
            throw new ConversationException("VALIDATION_ERROR", "Người nhận không hợp lệ.");
        }
        if (target == actor) {
            throw new ConversationException("VALIDATION_ERROR", "Không thể tự nhắn tin cho chính mình.");
        }
        int low = Math.min(actor, target);
        int high = Math.max(actor, target);
        try {
            return database.inTransaction(c -> {
                var accounts = conversations.lockPair(c, low, high);
                ChatAccess.requirePair(accounts,actor,version);
                // Guard cua dispatcher chay truoc transaction: actor co the bi khoa/xoa trong luc cho khoa.
                if (accounts.stream().noneMatch(a -> a.userId() == actor && a.available())) {
                    throw new Wrapped(new ConversationException("SESSION_REVOKED", "Phiên đăng nhập đã kết thúc."));
                }
                boolean targetAvailable = accounts.stream().anyMatch(a -> a.userId() == target && a.available());
                if (!targetAvailable) {
                    // Khoa/xoa/khong ton tai cung mot thong bao: khong lo trang thai tai khoan.
                    throw new Wrapped(new ConversationException("NOT_FOUND", "Không tìm thấy người dùng."));
                }
                if (conversations.blockedEitherWay(c, actor, target)) {
                    throw new Wrapped(new ConversationException("FORBIDDEN", "Không thể trò chuyện với người dùng này."));
                }
                // Chi nguoi mo thanh participant: nguoi nhan chua thay hoi thoai toi khi co tin dau
                // (MESSAGES.SEND them ho) hoac tu mo. Dong participant khong bi xoa khi an/xoa lich su.
                var created = conversations.insertDirect(c, low, high);
                // Rong: phia kia da tao (co the vua commit), doc lai ban da commit.
                long id = created.isPresent() ? created.get() : conversations.findDirect(c, low, high)
                        .orElseThrow(() -> new SQLException("DIRECT conversation vanished after conflict."));
                conversations.insertParticipant(c, id, actor);
                return id;
            });
        } catch (Wrapped w) {
            throw w.failure;
        }
    }

    /** cursor: chuoi nextCursor cua trang truoc, null cho trang dau. */
    public Page list(int actor, long version, String cursor, Integer pageSize) throws SQLException, ConversationException {
        int size = pageSize == null ? DEFAULT_PAGE : pageSize;
        if (size < 1 || size > MAX_PAGE) {
            throw new ConversationException("VALIDATION_ERROR", "pageSize phải từ 1 đến " + MAX_PAGE + ".");
        }
        long sortKey = Long.MAX_VALUE;
        long beforeId = Long.MAX_VALUE;
        if (cursor != null) {
            String[] parts = cursor.split(":", -1);
            try {
                if (parts.length != 2) throw new NumberFormatException();
                sortKey = Long.parseLong(parts[0]);
                beforeId = Long.parseLong(parts[1]);
                if (sortKey < 0 || beforeId <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                throw new ConversationException("VALIDATION_ERROR", "cursor không hợp lệ.");
            }
        }
        long k = sortKey;
        long b = beforeId;
        List<ConversationDao.Summary> rows;
        rows = database.inTransaction(c -> {
            ChatAccess.require(c,actor,version);
            return conversations.listForUser(c, actor, k, b, size + 1);
        });
        boolean more = rows.size() > size;
        List<ConversationDao.Summary> items = more ? rows.subList(0, size) : rows;
        var last = items.isEmpty() ? null : items.get(items.size() - 1);
        return new Page(List.copyOf(items), more, more ? last.sortKey() + ":" + last.conversationId() : null);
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
