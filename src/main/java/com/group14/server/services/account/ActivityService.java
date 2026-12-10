package com.group14.server.services.account;

import com.group14.server.dao.AdminDao;
import com.group14.server.dao.ActivityDao;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Records a client launch once for each authenticated account. */
public final class ActivityService {
    private final JdbcDatabase database;
    private final AdminDao users = new AdminDao();
    private final ActivityDao activity = new ActivityDao();

    public ActivityService(JdbcDatabase database) {
        this.database = database;
    }

    public boolean recordOpen(int actor, long version, UUID launchId, OffsetDateTime openedAt) throws SQLException {
        return database.inTransaction(connection -> {
            var user = users.lockUser(connection, actor, false);
            if (user == null || user.deleted() || !"ACTIVE".equals(user.status()) || user.version() != version) {
                return false;
            }
            activity.recordOpen(connection, actor, launchId, openedAt);
            return true;
        });
    }
}
