package com.group14.server.services.chat;

import com.group14.server.dao.UserDao;
import java.sql.Connection;
import java.sql.SQLException;

/** Session proof is rechecked inside the transaction; no network dependency in services. */
public final class ChatAccess {
    public static final class Denied extends RuntimeException {
        Denied() { super("Phiên đăng nhập đã kết thúc."); }
    }
    static void require(Connection c, int actor, long version) throws SQLException {
        var profile=new UserDao().lockProfile(c,actor,false).orElse(null);
        if(profile==null || profile.deleted() || !"ACTIVE".equals(profile.identity().status())
                || profile.authVersion()!=version) throw new Denied();
    }
    static void requirePair(java.util.List<com.group14.server.dao.ConversationDao.Account> accounts,int actor,long version) {
        if(accounts.stream().noneMatch(a->a.userId()==actor && a.available() && a.authVersion()==version))throw new Denied();
    }
}
