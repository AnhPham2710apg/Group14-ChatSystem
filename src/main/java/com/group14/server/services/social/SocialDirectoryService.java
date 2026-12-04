package com.group14.server.services.social;

import com.group14.server.dao.SocialDirectoryDao;
import com.group14.server.dao.UserDao;
import com.group14.server.models.SocialDirectory.*;
import com.group14.server.persistence.JdbcDatabase;
import java.io.*;
import java.sql.SQLException;
import java.util.*;
import static com.group14.server.services.social.SocialDirectoryException.Code.*;

/** Read-only business transaction; live session snapshots are supplied by the handler. */
public final class SocialDirectoryService {
    private final JdbcDatabase database;
    private final UserDao users = new UserDao();
    private final SocialDirectoryDao directory = new SocialDirectoryDao();
    public SocialDirectoryService(JdbcDatabase database) { this.database = Objects.requireNonNull(database); }

    public Page list(int actor, long authVersion, Kind kind, String query, boolean onlineOnly,
                     String cursor, int pageSize, Map<Integer, Set<Long>> onlineVersions) throws SQLException {
        if (kind == null || pageSize < 1 || pageSize > 100 || onlineOnly && kind != Kind.FRIENDS)
            throw invalid();
        String filter = query == null ? "" : query.strip();
        if (filter.codePointCount(0,filter.length()) > 100 || filter.codePoints().anyMatch(c -> c == 0 || c >= 0xD800 && c <= 0xDFFF))
            throw invalid();
        int after = decodeCursor(cursor, actor, kind.name(), filter, onlineOnly);
        Map<Integer, Set<Long>> snapshot = new HashMap<>();
        Objects.requireNonNull(onlineVersions).forEach((id, values) -> snapshot.put(id, Set.copyOf(values)));
        return database.inTransaction(c -> {
            var account = users.lockProfile(c, actor, false).orElse(null);
            if (account == null || account.deleted() || !account.identity().status().equals("ACTIVE") || account.authVersion() != authVersion)
                throw new SocialDirectoryException(SESSION_REVOKED,"Phiên đăng nhập đã kết thúc.");
            var rows = directory.list(c, actor, kind, filter, onlineOnly, after, pageSize + 1, snapshot);
            boolean more = rows.size() > pageSize;
            var items = more ? rows.subList(0, pageSize) : rows;
            return new Page(items, more, more ? encodeCursor(actor,kind.name(),filter,onlineOnly,items.getLast().userId()) : null);
        });
    }
    private static SocialDirectoryException invalid() {
        return new SocialDirectoryException(VALIDATION_ERROR,"Bộ lọc hoặc phân trang không hợp lệ.");
    }
    static String encodeCursor(int actor, String kind, String query, boolean online, int last) {
        try {
            var bytes = new ByteArrayOutputStream();
            try (var out = new DataOutputStream(bytes)) {
                out.writeInt(1); out.writeInt(actor); out.writeUTF(kind); out.writeUTF(query);
                out.writeBoolean(online); out.writeInt(last);
            }
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }
    static int decodeCursor(String cursor, int actor, String kind, String query, boolean online) {
        if (cursor == null) return 0;
        if (cursor.isBlank() || cursor.length() > 1024) throw invalid();
        try (var in = new DataInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(cursor)))) {
            if (in.readInt() != 1 || in.readInt() != actor || !in.readUTF().equals(kind)
                    || !in.readUTF().equals(query) || in.readBoolean() != online) throw invalid();
            int last = in.readInt();
            if (last <= 0 || in.read() != -1) throw invalid();
            return last;
        } catch (IOException | IllegalArgumentException e) { throw invalid(); }
    }
}
