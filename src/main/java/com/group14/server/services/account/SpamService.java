package com.group14.server.services.account;

import com.group14.server.dao.AdminDao;
import com.group14.server.dao.SpamDao;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.admin.AdminService.Failure;
import java.sql.SQLException;
import java.util.Set;

public final class SpamService {
    private static final Set<String> REASONS = Set.of("SPAM", "HARASSMENT", "SCAM", "OTHER");
    private static final int MAX_RECENT_REPORTS = 10;
    private final JdbcDatabase database;
    private final AdminDao users = new AdminDao();
    private final SpamDao reports = new SpamDao();

    public SpamService(JdbcDatabase database) {
        this.database = database;
    }

    public int submit(int reporter, long version, int reported, String reason, String detail) throws SQLException {
        if (reporter == reported || reason == null || !REASONS.contains(reason)) {
            throw new IllegalArgumentException("Người được báo cáo hoặc lý do không hợp lệ.");
        }
        String normalized = detail == null || detail.isBlank() ? null : detail.strip();
        if (("OTHER".equals(reason) && normalized == null) || (normalized != null
                && (normalized.codePointCount(0, normalized.length()) > 500
                || normalized.codePoints().anyMatch(c -> c == 0 || c >= 0xD800 && c <= 0xDFFF)))) {
            throw new IllegalArgumentException("Hãy nhập mô tả hợp lệ, tối đa 500 ký tự.");
        }
        return database.inTransaction(connection -> {
            int firstId = Math.min(reporter, reported);
            var first = users.lockUser(connection, firstId, true);
            var last = users.lockUser(connection, Math.max(reporter, reported), true);
            var actor = reporter == firstId ? first : last;
            var target = reporter == firstId ? last : first;
            if (actor == null || actor.deleted() || !"ACTIVE".equals(actor.status()) || actor.version() != version) {
                throw new Failure("SESSION_REVOKED", "Phiên đăng nhập đã kết thúc.");
            }
            if (target == null || target.deleted() || !"ACTIVE".equals(target.status())) {
                throw new Failure("NOT_FOUND", "Tài khoản được báo cáo không khả dụng.");
            }
            Integer previous = reports.reportInCycle(connection, reporter, reported);
            if (previous != null) {
                return previous;
            }
            if (reports.recentCount(connection, reporter) >= MAX_RECENT_REPORTS) {
                throw new Failure("RATE_LIMITED", "Bạn đã gửi quá nhiều báo cáo. Vui lòng thử lại sau.");
            }
            try {
                return reports.submit(connection, reporter, reported, reason, normalized);
            } catch (SQLException failure) {
                if ("23514".equals(failure.getSQLState())) {
                    throw new Failure("FORBIDDEN", "Chỉ báo cáo người đã gửi tin nhắn trực tiếp cho bạn.");
                }
                throw failure;
            }
        });
    }
}
