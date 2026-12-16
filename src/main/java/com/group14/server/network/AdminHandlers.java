package com.group14.server.network;

import com.google.gson.*;
import com.group14.common.protocol.Protocol;
import com.group14.server.dao.AdminDao;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.admin.AdminService;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Set;

/** Protocol boundary for B01–B05; actor/role never accepted from payload. */
public final class AdminHandlers {
    private AdminHandlers(){}
    @FunctionalInterface private interface Action {JsonObject run(AdminService.Actor actor,JsonObject p)throws SQLException;}
    private static void handler(Dispatcher d,String action,Set<String> allowed,Action work){d.on(action,(c,p)->{
        var proof=c.requireSession();
        if(!allowed.containsAll(p.keySet()))throw new ProtocolException("VALIDATION_ERROR","Trường không được phép.");
        try{return work.run(new AdminService.Actor(proof.userId(),proof.authVersion()),p);}catch(AdminService.Failure e){if(e.code().equals("SESSION_REVOKED"))d.registry().revoke(c,"ACCOUNT_UNAVAILABLE");throw new ProtocolException(e.code(),e.getMessage());}catch(IllegalArgumentException|java.time.DateTimeException e){throw new ProtocolException("VALIDATION_ERROR","Dữ liệu không hợp lệ.");}catch(SQLException e){if("23505".equals(e.getSQLState()))throw new ProtocolException("CONFLICT","Username/email đã tồn tại.");throw e;}
    });}
    private static JsonObject json(Object v){return Protocol.GSON.toJsonTree(v).getAsJsonObject();}
    private static String text(JsonObject p,String k){var v=p.get(k);if(v==null||v.isJsonNull())return null;if(!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isString())throw new IllegalArgumentException();return v.getAsString();}
    private static Integer number(JsonObject p,String k){var v=p.get(k);if(v==null||v.isJsonNull())return null;if(!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isNumber())throw new IllegalArgumentException();try{return v.getAsBigDecimal().intValueExact();}catch(ArithmeticException e){throw new IllegalArgumentException();}}
    private static int requiredInt(JsonObject p,String k){Integer v=number(p,k);if(v==null||v<1)throw new IllegalArgumentException();return v;}
    private static int size(JsonObject p){Integer n=number(p,"pageSize");return n==null?50:n;}
    private static LocalDate date(JsonObject p,String k){String v=text(p,k);return v==null||v.isBlank()?null:LocalDate.parse(v);}
    private static java.time.OffsetDateTime boundary(JsonObject p,String k){String v=text(p,k);if(v==null||v.isBlank())return null;if(v.length()==10)return LocalDate.parse(v).atStartOfDay(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).toOffsetDateTime();return java.time.OffsetDateTime.parse(v);}
    private static AdminDao.Identity identity(JsonObject p){return new AdminDao.Identity(text(p,"username"),text(p,"fullName"),text(p,"email"),text(p,"address"),date(p,"dob"),text(p,"gender"));}
    private static JsonObject user(AdminDao.UserRow row){JsonObject o=new JsonObject();o.add("user",Protocol.GSON.toJsonTree(row));return o;}
    public static Dispatcher install(Dispatcher d,JdbcDatabase db){return install(d,db,null);}
    public static Dispatcher install(Dispatcher d,JdbcDatabase db,
            com.group14.server.services.account.PasswordResetService resets){
        var s=new AdminService(db);
        if (resets != null) handler(d,"ADMIN.USERS.EMAIL_PASSWORD",Set.of("targetUserId"),(a,p)->{
            s.emailPassword(a,requiredInt(p,"targetUserId"),resets);
            JsonObject result=new JsonObject();
            result.addProperty("sent",true);
            return result;
        });
        var events = new GroupEvents(d, db);
        handler(d,"ADMIN.USERS.LIST",Set.of("query","status","sort","cursor","pageSize"),(a,p)->json(s.users(a,text(p,"query"),text(p,"status"),text(p,"sort"),text(p,"cursor"),size(p))));
        handler(d,"ADMIN.USERS.CREATE",Set.of("username","password","fullName","email","address","dob","gender"),(a,p)->user(s.create(a,identity(p),text(p,"password"))));
        handler(d,"ADMIN.USERS.UPDATE",Set.of("targetUserId","username","fullName","email","address","dob","gender"),(a,p)->user(s.update(a,requiredInt(p,"targetUserId"),identity(p))));
        handler(d,"ADMIN.USERS.SET_STATE",Set.of("targetUserId","state"),(a,p)->{
            int id=requiredInt(p,"targetUserId");String state=text(p,"state");var result=s.changeState(a,id,state);
            if(result.changed()&&!state.equals("ACTIVE"))d.registry().revokeOlderThan(id,result.authVersion(),state.equals("DELETED")?"ACCOUNT_DELETED":"ACCOUNT_LOCKED");
            if(result.changed())events.accountChanged(id);
            return user(result.user());
        });
        handler(d,"ADMIN.USERS.SET_PASSWORD",Set.of("targetUserId","newPassword"),(a,p)->{int id=requiredInt(p,"targetUserId");long version=s.password(a,id,text(p,"newPassword"));d.registry().revokeOlderThan(id,version,"PASSWORD_CHANGED");JsonObject o=new JsonObject();o.addProperty("changed",true);return o;});

        handler(d,"ADMIN.LOGINS.LIST",Set.of("targetUserId","order","cursor","pageSize"),(a,p)->json(s.logins(a,number(p,"targetUserId"),text(p,"order"),text(p,"cursor"),size(p))));
        handler(d,"ADMIN.FRIENDS.LIST",Set.of("targetUserId","cursor","pageSize"),(a,p)->json(s.friends(a,requiredInt(p,"targetUserId"),text(p,"cursor"),size(p))));
        handler(d,"ADMIN.FRIEND_STATS.LIST",Set.of("query","comparator","threshold","sort","cursor","pageSize"),(a,p)->{Integer t=number(p,"threshold");return json(s.stats(a,text(p,"query"),text(p,"comparator"),t==null?null:t.longValue(),text(p,"sort"),text(p,"cursor"),size(p)));});
        handler(d,"ADMIN.REGISTRATIONS.LIST",Set.of("from","until","query","sort","cursor","pageSize"),(a,p)->json(s.registrations(a,boundary(p,"from"),boundary(p,"until"),text(p,"query"),text(p,"sort"),text(p,"cursor"),size(p))));
        handler(d, "ADMIN.STATS.MONTHLY", Set.of("year", "type"), (a, p) -> {
            JsonObject result = new JsonObject();
            result.add("items", Protocol.GSON.toJsonTree(s.monthly(a, requiredInt(p, "year"), text(p, "type"))));
            return result;
        });
        handler(d, "ADMIN.ACTIVITY.LIST",
                Set.of("from", "until", "query", "comparator", "threshold", "sort", "cursor", "pageSize"),
                (a, p) -> json(s.activity(a, boundary(p, "from"), boundary(p, "until"), text(p, "query"),
                        text(p, "comparator"), number(p, "threshold"), text(p, "sort"), text(p, "cursor"), size(p))));
        handler(d, "ADMIN.SPAM.LIST",
                Set.of("from", "until", "username", "status", "sort", "cursor", "pageSize"),
                (a, p) -> json(s.spam(a, boundary(p, "from"), boundary(p, "until"), text(p, "username"),
                        text(p, "status"), text(p, "sort"), text(p, "cursor"), size(p))));
        handler(d, "ADMIN.SPAM.RESOLVE", Set.of("reportId", "resolution"), (a, p) -> {
            var resolved = s.resolveSpam(a, requiredInt(p, "reportId"), text(p, "resolution"));
            if (resolved.accountLocked()) {
                int target = resolved.report().reportedId();
                d.registry().revokeOlderThan(target,resolved.authVersion(), "ACCOUNT_LOCKED");
                events.accountChanged(target);
            }
            JsonObject result = new JsonObject();
            result.add("report", Protocol.GSON.toJsonTree(resolved.report()));
            return result;
        });
        return d;
    }
}
