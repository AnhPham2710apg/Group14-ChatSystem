package com.group14.server.dao;

import java.sql.*;
import java.time.*;
import java.util.*;

/** PostgreSQL read/write operations for B01–B05. The service owns the transaction. */
public final class AdminDao {
    public record UserRow(int userId, String username, String fullName, String email, String address,
                          LocalDate dob, String gender, String status, String role, OffsetDateTime createdAt) {}
    public record LoginRow(int loginId, Integer userId, String attemptedUsername, String fullName, String status, OffsetDateTime loginTime) {}
    public record FriendRow(int userId, String username, String fullName, String status) {}
    public record FriendStats(int userId, String username, String fullName, long directFriends, long friendsWithTwoHops) {}
    public record MonthCount(int month, long count) {}
    public record ActivityRow(int userId, String username, String fullName, OffsetDateTime createdAt,
                              long openCount, long directChatCount, long groupChatCount) {}
    public record Page<T>(List<T> items, boolean hasMore, String nextCursor) {}
    public record Identity(String username, String fullName, String email, String address, LocalDate dob, String gender) {}
    public record AuthState(String role, String status, boolean deleted, long version) {}

    public AuthState lockUser(Connection c, int id, boolean write) throws SQLException {
        try (var s = c.prepareStatement("SELECT role,status,deleted_at,auth_version FROM public.users WHERE user_id=? " +
                (write ? "FOR UPDATE" : "FOR SHARE"))) {
            s.setInt(1,id);
            try (var r=s.executeQuery()) { return r.next() ? new AuthState(r.getString(1),r.getString(2),r.getObject(3)!=null,r.getLong(4)) : null; }
        }
    }

    private Set<Integer> accountStateLockSet(Connection c, int admin, int target) throws SQLException {
        String sql = """
                SELECT member.user_id FROM public.group_members member
                JOIN public.group_members owner USING (group_id)
                WHERE owner.user_id=? AND owner.role='OWNER'
                """;
        Set<Integer> ids = new TreeSet<>(List.of(admin, target));
        try (var statement = c.prepareStatement(sql)) {
            statement.setInt(1, target);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    ids.add(rows.getInt(1));
                }
            }
        }
        return ids;
    }

    /** Acquire the full set before change_account_state can lock a group. */
    public Map<Integer, AuthState> lockAccountStateUsers(Connection c, int admin, int target)
            throws SQLException {
        var ids = accountStateLockSet(c, admin, target);
        Map<Integer, AuthState> accounts = new HashMap<>();
        for (int id : ids) {
            accounts.put(id, lockUser(c, id, true));
        }
        if (!ids.containsAll(accountStateLockSet(c, admin, target))) {
            throw new SQLException("Account state lock set changed", "40001");
        }
        return accounts;
    }

    private record Sort(String expression, String type, boolean descending) {}
    private static Sort userSort(String value) {
        return switch(value == null ? "NAME_ASC" : value) {
            case "NAME_ASC" -> new Sort("lower(full_name)","text",false);
            case "NAME_DESC" -> new Sort("lower(full_name)","text",true);
            case "USERNAME_ASC" -> new Sort("lower(username)","text",false);
            case "USERNAME_DESC" -> new Sort("lower(username)","text",true);
            case "CREATED_ASC" -> new Sort("created_at","timestamptz",false);
            case "CREATED_DESC" -> new Sort("created_at","timestamptz",true);
            case "EMAIL_ASC" -> new Sort("lower(email)","text",false);
            case "EMAIL_DESC" -> new Sort("lower(email)","text",true);
            default -> throw new IllegalArgumentException("Sort không hợp lệ.");
        };
    }
    private static Sort statisticSort(String value) {
        return switch(value == null ? "NAME_ASC" : value) {
            case "DIRECT_ASC" -> new Sort("direct_friends","bigint",false);
            case "DIRECT_DESC" -> new Sort("direct_friends","bigint",true);
            case "TWO_HOPS_ASC" -> new Sort("friends_with_two_hops","bigint",false);
            case "TWO_HOPS_DESC" -> new Sort("friends_with_two_hops","bigint",true);
            case "EMAIL_ASC","EMAIL_DESC" -> throw new IllegalArgumentException("Sort không hợp lệ.");
            default -> userSort(value);
        };
    }
    private static String pattern(String q) { return "%"+q.replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"%"; }
    private static void search(String q, List<String> clauses,List<Object> args) { search(q,clauses,args,false); }
    private static void search(String q, List<String> clauses,List<Object> args,boolean email) {
        if(q!=null&&!q.isBlank()) { if(q.length()>200)throw new IllegalArgumentException("Từ khóa quá dài."); clauses.add("(username ILIKE ? ESCAPE '\\' OR full_name ILIKE ? ESCAPE '\\'"+(email?" OR email ILIKE ? ESCAPE '\\'":"")+")"); args.add(pattern(q.strip()));args.add(pattern(q.strip()));if(email)args.add(pattern(q.strip())); }
    }
    private interface Mapper<T>{T read(ResultSet r)throws SQLException;}
    private static <T> Page<T> page(Connection c,String table,String columns,String id,Sort sort,List<String> where,
                                    List<Object> args,String cursor,int size,Mapper<T> mapper)throws SQLException {
        if(size<1||size>100)throw new IllegalArgumentException("pageSize phải từ 1 đến 100.");
        if(cursor!=null&&!cursor.isBlank()) {
            try {
                if(cursor.length()>2048)throw new IllegalArgumentException();
                String[] fields=cursor.split(":",3);
                if(fields.length!=3||!fields[0].equals(sort.expression()+"/"+sort.descending()))throw new IllegalArgumentException();
                int lastId=Integer.parseInt(fields[1]); if(lastId<=0)throw new IllegalArgumentException();
                String key=new String(Base64.getUrlDecoder().decode(fields[2]),java.nio.charset.StandardCharsets.UTF_8);
                if(sort.type().equals("bigint"))Long.parseLong(key);
                if(sort.type().equals("timestamptz"))OffsetDateTime.parse(key);
                where.add("("+sort.expression()+", "+id+") "+(sort.descending()?"<":">")+" (CAST(? AS "+sort.type()+"),?)");args.add(key);args.add(lastId);
            } catch(RuntimeException e){throw new IllegalArgumentException("Cursor không hợp lệ.");}
        }
        String direction=sort.descending()?" DESC":" ASC";
        String sql="SELECT "+columns+", "+sort.expression()+" AS sort_key, "+id+" AS page_id FROM "+table+
                (where.isEmpty()?"":" WHERE "+String.join(" AND ",where))+" ORDER BY "+sort.expression()+direction+", "+id+direction+" LIMIT ?";
        args.add(size+1);List<T> rows=new ArrayList<>();String next=null;boolean more=false;
        try(var s=c.prepareStatement(sql)){
            for(int i=0;i<args.size();i++)s.setObject(i+1,args.get(i));
            try(var r=s.executeQuery()) {while(r.next()){
                if(rows.size()==size){more=true;break;}
                rows.add(mapper.read(r));String key=sort.type().equals("timestamptz")?r.getObject("sort_key",OffsetDateTime.class).toString():r.getString("sort_key");
                next=sort.expression()+"/"+sort.descending()+":"+r.getInt("page_id")+":"+Base64.getUrlEncoder().withoutPadding().encodeToString(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }}
        }
        return new Page<>(List.copyOf(rows),more,more?next:null);
    }
    private static final String USER_COLUMNS="user_id,username,full_name,email,address,dob,gender,CASE WHEN deleted_at IS NOT NULL THEN 'DELETED' ELSE status END AS status,role,created_at";
    private static UserRow user(ResultSet r)throws SQLException{return new UserRow(r.getInt("user_id"),r.getString("username"),r.getString("full_name"),r.getString("email"),r.getString("address"),r.getObject("dob",LocalDate.class),r.getString("gender"),r.getString("status"),r.getString("role"),r.getObject("created_at",OffsetDateTime.class));}
    public Page<UserRow> users(Connection c,String q,String status,String sort,String cursor,int size,OffsetDateTime from,OffsetDateTime until)throws SQLException{
        List<String>w=new ArrayList<>();List<Object>a=new ArrayList<>();search(q,w,a,true);
        if(status!=null&&!status.equals("ALL"))switch(status){case "ACTIVE","LOCKED"->{w.add("deleted_at IS NULL AND status=?");a.add(status);}case "DELETED"->w.add("deleted_at IS NOT NULL");default->throw new IllegalArgumentException("Trạng thái không hợp lệ.");}
        if(from!=null){w.add("created_at>=?");a.add(from);}if(until!=null){w.add("created_at<?");a.add(until);}
        return page(c,"public.users",USER_COLUMNS,"user_id",userSort(sort),w,a,cursor,size,AdminDao::user);
    }
    public UserRow byId(Connection c,int id)throws SQLException{try(var s=c.prepareStatement("SELECT "+USER_COLUMNS+" FROM public.users WHERE user_id=?")){s.setInt(1,id);try(var r=s.executeQuery()){return r.next()?user(r):null;}}}
    public UserRow create(Connection c,Identity d,String hash)throws SQLException{
        try(var s=c.prepareStatement("INSERT INTO public.users(username,full_name,email,address,dob,gender,password_hash,role) VALUES(?,?,?,?,?,?,?,'USER') RETURNING user_id")){
            bindIdentity(s,d);s.setString(7,hash);try(var r=s.executeQuery()){if(!r.next())throw new SQLException("No user id");return byId(c,r.getInt(1));}
        }
    }
    public UserRow update(Connection c,int id,Identity d)throws SQLException{
        try(var s=c.prepareStatement("UPDATE public.users SET username=?,full_name=?,email=?,address=?,dob=?,gender=? WHERE user_id=? AND deleted_at IS NULL")){bindIdentity(s,d);s.setInt(7,id);if(s.executeUpdate()!=1)throw new IllegalArgumentException("Không tìm thấy tài khoản.");}return byId(c,id);
    }
    private static void bindIdentity(PreparedStatement s,Identity d)throws SQLException{s.setString(1,d.username());s.setString(2,d.fullName());s.setString(3,d.email());s.setString(4,d.address());s.setObject(5,d.dob(),Types.DATE);s.setString(6,d.gender());}
    public UserRow state(Connection c,int id,String status)throws SQLException{
        boolean deleted=status.equals("DELETED");try(var s=c.prepareStatement("SELECT public.change_account_state(?,?,?)")){s.setInt(1,id);s.setString(2,deleted?"LOCKED":status);s.setBoolean(3,deleted);s.execute();}return byId(c,id);
    }
    public long password(Connection c,int id,String hash)throws SQLException{
        try(var s=c.prepareStatement("UPDATE public.users SET password_hash=? WHERE user_id=? AND deleted_at IS NULL RETURNING auth_version")){
            s.setString(1,hash);s.setInt(2,id);
            try(var rows=s.executeQuery()){if(!rows.next())throw new IllegalArgumentException("Không tìm thấy tài khoản.");return rows.getLong(1);}
        }
    }

    public Page<LoginRow> logins(Connection c,Integer target,String order,String cursor,int size)throws SQLException{
        List<String>w=new ArrayList<>();List<Object>a=new ArrayList<>();if(target!=null){w.add("user_id=?");a.add(target);}boolean descending=order==null||order.equals("DESC");if(!descending&&!order.equals("ASC"))throw new IllegalArgumentException("Order không hợp lệ.");
        // LEFT JOIN preserves unknown/deleted-user audit entries. Names reflect the linked account now;
        // attempted_username remains the historical login identity and is never rewritten on rename.
        String source="(SELECT l.login_id,l.user_id,l.attempted_username,l.status,l.login_time,"
            +"COALESCE(u.full_name,'') AS full_name FROM public.logins l LEFT JOIN public.users u ON u.user_id=l.user_id) audit";
        return page(c,source,"login_id,user_id,attempted_username,full_name,status,login_time","login_id",new Sort("login_time","timestamptz",descending),w,a,cursor,size,r->new LoginRow(r.getInt("login_id"),r.getObject("user_id",Integer.class),r.getString("attempted_username"),r.getString("full_name"),r.getString("status"),r.getObject("login_time",OffsetDateTime.class)));
    }
    public Page<FriendRow> friends(Connection c,int target,String cursor,int size)throws SQLException{
        return page(c,"(SELECT u.user_id,u.username,u.full_name,u.status FROM public.friend_edges e JOIN public.users u ON u.user_id=e.target WHERE e.source=?) f","user_id,username,full_name,status","user_id",userSort("NAME_ASC"),new ArrayList<>(),new ArrayList<>(List.of(target)),cursor,size,r->new FriendRow(r.getInt(1),r.getString(2),r.getString(3),r.getString(4)));
    }
    public Page<FriendStats> statistics(Connection c,String q,String comparator,Long threshold,String sort,String cursor,int size)throws SQLException{
        List<String>w=new ArrayList<>();List<Object>a=new ArrayList<>();search(q,w,a);
        if(comparator!=null){if(threshold==null||threshold<0)throw new IllegalArgumentException("Ngưỡng không hợp lệ.");String op=switch(comparator){case "GT"->">";case "LT"->"<";case "GE"->">=";case "LE"->"<=";case "EQ"->"=";default->throw new IllegalArgumentException("Bộ lọc không hợp lệ.");};w.add("direct_friends "+op+" ?");a.add(threshold);}
        return page(c,"public.friend_statistics","user_id,username,full_name,direct_friends,friends_with_two_hops","user_id",statisticSort(sort),w,a,cursor,size,r->new FriendStats(r.getInt(1),r.getString(2),r.getString(3),r.getLong(4),r.getLong(5)));
    }
    public List<MonthCount> months(Connection c,int year)throws SQLException{
        return months(c, year, "REGISTRATIONS");
    }

    public List<MonthCount> months(Connection c, int year, String type) throws SQLException {
        if (year < 1900 || year > 9998) {
            throw new IllegalArgumentException("Năm không hợp lệ.");
        }
        String column = switch (Objects.toString(type, "")) {
            case "REGISTRATIONS" -> "registrations";
            case "ACTIVITY" -> "active_users";
            default -> throw new IllegalArgumentException("Loại thống kê không hợp lệ.");
        };
        List<MonthCount> months = new ArrayList<>();
        try (var statement = c.prepareStatement(
                "SELECT month," + column + " FROM public.monthly_statistics(?) ORDER BY month")) {
            statement.setInt(1, year);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    months.add(new MonthCount(rows.getInt(1), rows.getLong(2)));
                }
            }
        }
        return List.copyOf(months);
    }

    public Page<ActivityRow> activity(Connection c, OffsetDateTime from, OffsetDateTime until, String query,
                                      String comparator, Integer threshold, String sort, String cursor, int size)
            throws SQLException {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>(List.of(from, until));
        search(query, where, args);
        if (comparator != null) {
            if (threshold == null || threshold < 0) {
                throw new IllegalArgumentException("Ngưỡng số lượt mở không hợp lệ.");
            }
            String operator = switch (comparator) {
                case "GT" -> ">";
                case "LT" -> "<";
                case "GE" -> ">=";
                case "EQ" -> "=";
                case "LE" -> "<=";
                default -> throw new IllegalArgumentException("Bộ lọc không hợp lệ.");
            };
            where.add("open_count " + operator + " ?");
            args.add(threshold);
        }
        Sort order = switch (Objects.toString(sort, "NAME_ASC")) {
            case "OPENS_ASC" -> new Sort("open_count", "bigint", false);
            case "OPENS_DESC" -> new Sort("open_count", "bigint", true);
            default -> userSort(sort);
        };
        return page(c, "public.activity_statistics(?,?)", "*", "user_id", order, where, args, cursor, size,
                rows -> new ActivityRow(rows.getInt("user_id"), rows.getString("username"),
                        rows.getString("full_name"), rows.getObject("created_at", OffsetDateTime.class),
                        rows.getLong("open_count"), rows.getLong("people_chatted"), rows.getLong("groups_chatted")));
    }

    public Page<SpamDao.Report> spam(Connection c, OffsetDateTime from, OffsetDateTime until, String username,
                                    String status, String sort, String cursor, int size) throws SQLException {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (from != null) {
            where.add("created_at>=?");
            args.add(from);
        }
        if (until != null) {
            where.add("created_at<?");
            args.add(until);
        }
        if (username != null && !username.isBlank()) {
            if (username.length() > 200) {
                throw new IllegalArgumentException("Từ khóa quá dài.");
            }
            where.add("(reporter_username ILIKE ? ESCAPE '\\' OR reported_username ILIKE ? ESCAPE '\\'"
                    + " OR reporter_email ILIKE ? ESCAPE '\\' OR reported_email ILIKE ? ESCAPE '\\')");
            for (int i = 0; i < 4; i++) {
                args.add(pattern(username.strip()));
            }
        }
        if (status != null && !status.equals("ALL")) {
            if (!Set.of("PENDING", "PROCESSED", "DISMISSED").contains(status)) {
                throw new IllegalArgumentException("Trạng thái báo cáo không hợp lệ.");
            }
            where.add("status=?");
            args.add(status);
            if (status.equals("PENDING")) {
                where.add("account_status='ACTIVE' AND deleted_at IS NULL"
                        + " AND (last_unlocked_at IS NULL OR created_at>=last_unlocked_at)");
            }
        }
        Sort order = switch (Objects.toString(sort, "CREATED_DESC")) {
            case "CREATED_ASC" -> new Sort("created_at", "timestamptz", false);
            case "CREATED_DESC" -> new Sort("created_at", "timestamptz", true);
            case "USERNAME_ASC" -> new Sort("lower(reported_username)", "text", false);
            case "USERNAME_DESC" -> new Sort("lower(reported_username)", "text", true);
            default -> throw new IllegalArgumentException("Cách sắp xếp báo cáo không hợp lệ.");
        };
        return page(c, SpamDao.ROWS, "*", "report_id", order, where, args, cursor, size, SpamDao::read);
    }
}
