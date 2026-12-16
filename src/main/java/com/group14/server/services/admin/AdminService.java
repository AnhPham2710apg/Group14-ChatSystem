package com.group14.server.services.admin;

import com.group14.server.dao.AdminDao;
import com.group14.server.dao.SpamDao;
import com.group14.server.dao.UserDao;
import com.group14.server.services.account.PasswordResetService;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.*;
import java.time.*;
import java.util.Set;
import org.mindrot.jbcrypt.BCrypt;

/** Recheck the authenticated actor from the database within the same transaction as each operation. */
public final class AdminService {
    public record Actor(int userId,long authVersion) {}
    public record StateChange(AdminDao.UserRow user,boolean changed,long authVersion) {}
    public record SpamResolution(SpamDao.Report report, boolean accountLocked,long authVersion) {}
    public static final class Failure extends RuntimeException {
        private final String code;
        public Failure(String code,String message){super(message);this.code=code;}
        public String code(){return code;}
    }
    private final JdbcDatabase database;
    private final AdminDao dao=new AdminDao();
    private final SpamDao reports = new SpamDao();
    public AdminService(JdbcDatabase database){this.database=database;}
    private <T>T read(Actor actor,JdbcDatabase.SqlWork<T> work)throws SQLException{return database.inTransaction(c->{authorize(c,actor,false);return work.execute(c);});}
    private void authorize(Connection c,Actor actor,boolean write)throws SQLException{
        if(actor==null)throw new Failure("UNAUTHENTICATED","Vui lòng đăng nhập.");
        var state=dao.lockUser(c,actor.userId(),write);
        checkActor(state,actor);
    }
    private void checkActor(AdminDao.AuthState state,Actor actor){
        if(state==null||state.deleted()||!state.status().equals("ACTIVE")||state.version()!=actor.authVersion())throw new Failure("SESSION_REVOKED","Phiên đã kết thúc.");
        if(!state.role().equals("ADMIN"))throw new Failure("FORBIDDEN","Cần quyền quản trị.");
    }
    private AdminDao.AuthState target(Connection c,Actor actor,int id)throws SQLException{
        return target(c,actor,id,false);
    }
    private AdminDao.AuthState target(Connection c,Actor actor,int id,boolean allowDeleted)throws SQLException{
        requireOtherAccount(actor, id);
        AdminDao.AuthState a,t;if(actor.userId()<id){a=dao.lockUser(c,actor.userId(),true);t=dao.lockUser(c,id,true);}else{t=dao.lockUser(c,id,true);a=dao.lockUser(c,actor.userId(),true);}checkActor(a,actor);
        return requireUserTarget(t, allowDeleted);
    }
    private static void requireOtherAccount(Actor actor, int id) {
        if (actor == null) throw new Failure("UNAUTHENTICATED", "Vui lòng đăng nhập.");
        if (id <= 0 || id == actor.userId())
            throw new Failure("FORBIDDEN", "Không được tự quản trị tài khoản đang đăng nhập.");
    }
    private static AdminDao.AuthState requireUserTarget(AdminDao.AuthState target, boolean allowDeleted) {
        if (target == null || target.deleted() && !allowDeleted)
            throw new Failure("NOT_FOUND", "Không tìm thấy tài khoản.");
        if (!target.role().equals("USER"))
            throw new Failure("FORBIDDEN", "Chỉ quản trị tài khoản USER trong phạm vi V2.");
        return target;
    }
    private <T> T accountStateTransaction(JdbcDatabase.SqlWork<T> work) throws SQLException {
        for (int attempt = 1; ; attempt++) {
            try {
                return database.inTransaction(work);
            } catch (SQLException failure) {
                String state = failure.getSQLState();
                if (attempt == 3 || !("40001".equals(state) || "40P01".equals(state))) {
                    throw failure;
                }
            }
        }
    }
    private static String required(String s,int max,String field){if(s==null||s.isBlank()||s.strip().codePointCount(0,s.strip().length())>max||s.indexOf(0)>=0)throw new IllegalArgumentException(field+" không hợp lệ.");return s.strip();}
    private static AdminDao.Identity validate(AdminDao.Identity d){String email=required(d.email(),100,"Email");if(!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))throw new IllegalArgumentException("Email không hợp lệ.");String gender=d.gender()==null?"OTHER":d.gender();if(!Set.of("MALE","FEMALE","OTHER").contains(gender))throw new IllegalArgumentException("Giới tính không hợp lệ.");if(d.dob()!=null&&d.dob().isAfter(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"))))throw new IllegalArgumentException("Ngày sinh không hợp lệ.");return new AdminDao.Identity(required(d.username(),50,"Username"),required(d.fullName(),100,"Họ tên"),email,d.address()==null||d.address().isBlank()?null:required(d.address(),255,"Địa chỉ"),d.dob(),gender);}
    private static String hash(String password){if(password==null||password.isBlank()||password.codePoints().anyMatch(ch->ch==0||ch>=0xD800&&ch<=0xDFFF)||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new IllegalArgumentException("Mật khẩu phải hợp lệ và không quá 72 byte UTF-8.");return BCrypt.hashpw(password,BCrypt.gensalt(12));}
    public AdminDao.Page<AdminDao.UserRow> users(Actor a,String q,String status,String sort,String cursor,int size)throws SQLException{return read(a,c->dao.users(c,q,status,sort,cursor,size,null,null));}
    public AdminDao.UserRow create(Actor a,AdminDao.Identity d,String password)throws SQLException{var normalized=validate(d);read(a,c->null);String encrypted=hash(password);return read(a,c->dao.create(c,normalized,encrypted));}
    public AdminDao.UserRow update(Actor a,int target,AdminDao.Identity d)throws SQLException{var normalized=validate(d);return database.inTransaction(c->{target(c,a,target);return dao.update(c,target,normalized);});}
    public StateChange changeState(Actor a,int target,String status)throws SQLException{
        if(status==null||!Set.of("ACTIVE","LOCKED","DELETED").contains(status))throw new IllegalArgumentException("Trạng thái không hợp lệ.");
        requireOtherAccount(a, target);
        return accountStateTransaction(c -> {
            var accounts = dao.lockAccountStateUsers(c, a.userId(), target);
            checkActor(accounts.get(a.userId()), a);
            var before = requireUserTarget(accounts.get(target), status.equals("DELETED"));
            boolean changed=!before.deleted()&&!status.equals(before.status());
            var row=changed?dao.state(c,target,status):dao.byId(c,target);
            return new StateChange(row,changed,dao.lockUser(c,target,true).version());
        });
    }
    public AdminDao.UserRow state(Actor a,int target,String status)throws SQLException{return changeState(a,target,status).user();}
    public void emailPassword(Actor actor, int id, PasswordResetService resets) throws SQLException {
        var users = new UserDao();
        boolean sent = resets.requestForAdmin(c -> {
            var user = target(c,actor,id);
            if (!"ACTIVE".equals(user.status()))
                throw new Failure("FORBIDDEN","Chỉ gửi cho người dùng đang hoạt động.");
            return users.findForPasswordChange(c,id,true).orElseThrow();
        });
        if (!sent) throw new Failure("DEPENDENCY_UNAVAILABLE",
                "Chưa thể cấp mật khẩu qua email. Vui lòng kiểm tra cấu hình gửi thư và thử lại sau một phút.");
    }

    public long password(Actor a,int target,String password)throws SQLException{read(a,c->null);String encrypted=hash(password);return database.inTransaction(c->{target(c,a,target);return dao.password(c,target,encrypted);});}
    public AdminDao.Page<AdminDao.LoginRow> logins(Actor a,Integer target,String order,String cursor,int size)throws SQLException{return read(a,c->dao.logins(c,target,order,cursor,size));}
    public AdminDao.Page<AdminDao.FriendRow> friends(Actor a,int target,String cursor,int size)throws SQLException{return read(a,c->{if(dao.byId(c,target)==null)throw new Failure("NOT_FOUND","Không tìm thấy tài khoản.");return dao.friends(c,target,cursor,size);});}
    public AdminDao.Page<AdminDao.FriendStats> stats(Actor a,String q,String comparator,Long threshold,String sort,String cursor,int size)throws SQLException{return read(a,c->dao.statistics(c,q,comparator,threshold,sort,cursor,size));}
    public AdminDao.Page<AdminDao.UserRow> registrations(Actor a,LocalDate from,LocalDate until,String q,String sort,String cursor,int size)throws SQLException{if(from==null||until==null)throw new IllegalArgumentException("Thiếu mốc ngày.");ZoneId zone=ZoneId.of("Asia/Ho_Chi_Minh");return registrations(a,from.atStartOfDay(zone).toOffsetDateTime(),until.atStartOfDay(zone).toOffsetDateTime(),q,sort,cursor,size);}
    public AdminDao.Page<AdminDao.UserRow> registrations(Actor a,OffsetDateTime from,OffsetDateTime until,String q,String sort,String cursor,int size)throws SQLException{if(from==null||until==null||!from.isBefore(until))throw new IllegalArgumentException("Khoảng thời gian [from, until) không hợp lệ.");return read(a,c->dao.users(c,q,null,sort,cursor,size,from,until));}
    public java.util.List<AdminDao.MonthCount> monthly(Actor a,int year)throws SQLException{return read(a,c->dao.months(c,year));}

    public java.util.List<AdminDao.MonthCount> monthly(Actor actor, int year, String type) throws SQLException {
        return read(actor, connection -> dao.months(connection, year, type));
    }

    public AdminDao.Page<AdminDao.ActivityRow> activity(Actor actor, OffsetDateTime from, OffsetDateTime until,
            String query, String comparator, Integer threshold, String sort, String cursor, int size)
            throws SQLException {
        if (from == null || until == null || !from.isBefore(until)) {
            throw new IllegalArgumentException("Khoảng thời gian [from, until) không hợp lệ.");
        }
        return read(actor, connection -> dao.activity(connection, from, until, query, comparator, threshold,
                sort, cursor, size));
    }

    public AdminDao.Page<SpamDao.Report> spam(Actor actor, OffsetDateTime from, OffsetDateTime until, String username,
            String status, String sort, String cursor, int size) throws SQLException {
        if (from != null && until != null && !from.isBefore(until)) {
            throw new IllegalArgumentException("Khoảng thời gian [from, until) không hợp lệ.");
        }
        return read(actor, connection -> dao.spam(connection, from, until, username, status, sort, cursor, size));
    }

    public SpamResolution resolveSpam(Actor actor, int reportId, String resolution) throws SQLException {
        boolean locksAccount = "PROCESSED".equals(resolution);
        if (!locksAccount && !"DISMISSED".equals(resolution)) {
            throw new IllegalArgumentException("Cách xử lý báo cáo không hợp lệ.");
        }
        Integer reportedId = read(actor, connection -> {
            var report = reports.find(connection, reportId);
            return report == null ? null : report.reportedId();
        });
        if (reportedId == null) {
            throw new Failure("NOT_FOUND", "Không tìm thấy báo cáo.");
        }
        return accountStateTransaction(connection -> {
            var accounts = dao.lockAccountStateUsers(connection, actor.userId(), reportedId);
            var reported = accounts.get(reportedId);
            checkActor(accounts.get(actor.userId()), actor);
            var report = reports.find(connection, reportId);
            if (resolution.equals(report.status())) {
                return new SpamResolution(report, false,reported==null?0:reported.version());
            }
            if (!reports.currentPending(connection, reportId)) {
                throw new Failure("CONFLICT", "Báo cáo không còn chờ xử lý trong chu kỳ hiện tại.");
            }
            if (locksAccount) {
                if (reported == null || !"USER".equals(reported.role())) {
                    throw new Failure("FORBIDDEN", "Chỉ được khóa tài khoản USER.");
                }
                dao.state(connection, reportedId, "LOCKED");
            } else {
                reports.dismiss(connection, reportId);
            }
            return new SpamResolution(reports.find(connection, reportId), locksAccount,dao.lockUser(connection,reportedId,true).version());
        });
    }
}
