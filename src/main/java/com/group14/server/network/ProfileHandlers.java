package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Profile JSON boundary. Identity, account state and auth version cannot be supplied by client. */
public final class ProfileHandlers {
    private ProfileHandlers() {}
    public static Dispatcher install(Dispatcher dispatcher,JdbcDatabase database) {
        var service=new ProfileService(database);
        dispatcher.on("ACCOUNT.GET",(c,p) -> {
            only(p,Set.of());
            return execute(dispatcher,c,(actor,version) -> service.get(actor,version));
        });
        dispatcher.on("ACCOUNT.UPDATE",(c,p) -> {
            only(p,Set.of("fullName","email","address","dob","gender"));
            String date=text(p,"dob");
            LocalDate dob;
            try { dob=date==null || date.isBlank()?null:LocalDate.parse(date); }
            catch(DateTimeParseException e) { throw new ProtocolException("VALIDATION_ERROR","Ngày sinh không hợp lệ.",Map.of("dob","Ngày sinh cần theo dạng yyyy-MM-dd.")); }
            var request=new ProfileUpdateRequest(text(p,"fullName"),text(p,"email"),text(p,"address"),dob,text(p,"gender"));
            return execute(dispatcher,c,(actor,version) -> service.update(actor,version,request));
        });
        return dispatcher;
    }
    private interface Work { com.group14.server.models.AccountIdentity run(int actor,long version) throws SQLException; }
    private static JsonObject execute(Dispatcher dispatcher,ClientConnection connection,Work work) throws ProtocolException {
        try {
            Integer actor=connection.userId();
            if(actor==null) throw new ProtocolException("UNAUTHENTICATED","Vui lòng đăng nhập.");
            var identity=work.run(actor,connection.authVersion());
            var result=new JsonObject();result.add("user",Protocol.GSON.toJsonTree(identity));return result;
        } catch(ProfileException e) {
            if(e.code()==ProfileException.Code.SESSION_REVOKED) dispatcher.registry().revoke(connection,"ACCOUNT_UNAVAILABLE");
            throw new ProtocolException(e.code().name(),e.getMessage(),e.fieldErrors());
        } catch(SQLException e) {
            System.err.println("[ERROR] profile DB access failed, SQLState="+e.getSQLState());
            throw new ProtocolException("DEPENDENCY_UNAVAILABLE","Không thể đọc hoặc lưu hồ sơ. Vui lòng thử lại.");
        }
    }
    private static void only(JsonObject payload,Set<String> fields) throws ProtocolException {
        if(!fields.containsAll(payload.keySet())) throw new ProtocolException("VALIDATION_ERROR","Yêu cầu chứa trường không được phép.");
    }
    private static String text(JsonObject payload,String field) throws ProtocolException {
        var v=payload.get(field);if(v==null || v.isJsonNull())return null;
        if(!v.isJsonPrimitive() || !v.getAsJsonPrimitive().isString()) throw new ProtocolException("VALIDATION_ERROR","Dữ liệu nhập không hợp lệ.",Map.of(field,"Trường này cần là chuỗi."));
        return v.getAsString();
    }
}
