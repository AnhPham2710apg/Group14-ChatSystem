package com.group14.server.services.account;

import com.group14.server.dao.UserDao;
import com.group14.server.network.ClientConnection;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.SQLException;

/** Authorization state is read from DB for each dispatch, including password/role changes. */
public final class AccountAccessService {
    private final JdbcDatabase database;
    private final UserDao users = new UserDao();

    public AccountAccessService(JdbcDatabase database) { this.database = database; }

    public boolean isValid(ClientConnection connection) throws SQLException {
        Integer actor = connection.userId();
        if (actor == null) return false;
        try (var db = database.openConnection()) {
            var state = users.findAccessState(db, actor).orElse(null);
            return state != null && state.active() && state.authVersion() == connection.authVersion()
                    && state.role().equals(connection.role());
        }
    }
}
