package com.group14.server.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

/** Uses the V1 constraints and the canonical direct-message report function. */
public final class SpamDao {
    public record Report(int reportId, int reporterId, String reporterUsername, int reportedId,
                         String reportedUsername, String reasonCode, String reasonDetail, String status,
                         OffsetDateTime createdAt, OffsetDateTime processedAt) {}

    static final String ROWS = """
            (SELECT r.*, reporter.username AS reporter_username, reported.username AS reported_username,
                    reporter.email AS reporter_email, reported.email AS reported_email,
                    reported.last_unlocked_at, reported.status AS account_status, reported.deleted_at
             FROM public.spam_reports r
             JOIN public.users reporter ON reporter.user_id=r.reporter_id
             JOIN public.users reported ON reported.user_id=r.reported_id) reports
            """;

    public static Report read(ResultSet rows) throws SQLException {
        return new Report(rows.getInt("report_id"), rows.getInt("reporter_id"), rows.getString("reporter_username"),
                rows.getInt("reported_id"), rows.getString("reported_username"), rows.getString("reason_code"),
                rows.getString("reason_detail"), rows.getString("status"), rows.getObject("created_at", OffsetDateTime.class),
                rows.getObject("processed_at", OffsetDateTime.class));
    }

    public Report find(Connection connection, int reportId) throws SQLException {
        try (var statement = connection.prepareStatement("SELECT * FROM " + ROWS + " WHERE report_id=?")) {
            statement.setInt(1, reportId);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? read(rows) : null;
            }
        }
    }

    public Integer reportInCycle(Connection connection, int reporter, int reported) throws SQLException {
        String sql = """
                SELECT r.report_id FROM public.spam_reports r JOIN public.users u ON u.user_id=r.reported_id
                WHERE r.reporter_id=? AND r.reported_id=?
                  AND (u.last_unlocked_at IS NULL OR r.created_at>=u.last_unlocked_at)
                ORDER BY r.created_at,r.report_id LIMIT 1
                """;
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, reporter);
            statement.setInt(2, reported);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? rows.getInt(1) : null;
            }
        }
    }

    public long recentCount(Connection connection, int reporter) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT count(*) FROM public.spam_reports
                WHERE reporter_id=? AND created_at>=clock_timestamp()-interval '10 minutes'
                """)) {
            statement.setInt(1, reporter);
            try (var rows = statement.executeQuery()) {
                rows.next();
                return rows.getLong(1);
            }
        }
    }

    public int submit(Connection connection, int reporter, int reported, String reason, String detail)
            throws SQLException {
        try (var statement = connection.prepareStatement("SELECT public.submit_spam(?,?,?,?)")) {
            statement.setInt(1, reporter);
            statement.setInt(2, reported);
            statement.setString(3, reason);
            statement.setString(4, detail);
            try (var rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    public boolean currentPending(Connection connection, int reportId) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT 1 FROM public.pending_spam_current_cycle WHERE report_id=?")) {
            statement.setInt(1, reportId);
            try (var rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public void dismiss(Connection connection, int reportId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE public.spam_reports SET status='DISMISSED',processed_at=clock_timestamp()
                WHERE report_id=? AND status='PENDING'
                """)) {
            statement.setInt(1, reportId);
            statement.executeUpdate();
        }
    }
}
