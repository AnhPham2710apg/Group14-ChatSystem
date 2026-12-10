package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.models.BlockDirectory.Change;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.social.*;
import java.sql.SQLException;
import java.util.Set;

public final class BlockHandlers {
    private BlockHandlers() {}
    @FunctionalInterface private interface Mutation {Change run(int actor,long version,int target)throws SQLException;}
    public static Dispatcher install(Dispatcher dispatcher,JdbcDatabase database){
        var service=new BlockService(database);
        mutation(dispatcher,"BLOCKS.ADD",service::add);mutation(dispatcher,"BLOCKS.REMOVE",service::remove);
        dispatcher.on("BLOCKS.LIST",(c,p)->{
            if(!Set.of("query","cursor","pageSize").containsAll(p.keySet()))throw invalid();
            int actor=actor(c);
            try{return Protocol.GSON.toJsonTree(service.list(actor,c.authVersion(),text(p,"query"),text(p,"cursor"),size(p))).getAsJsonObject();}
            catch(BlockException e){throw mapped(dispatcher,c,e);}
        });
        return dispatcher;
    }
    private static void mutation(Dispatcher d,String action,Mutation work){
        d.on(action,(c,p)->{
            if(!p.keySet().equals(Set.of("targetUserId")))throw invalid();int actor=actor(c);
            try{
                var change=work.run(actor,c.authVersion(),number(p,"targetUserId",Integer.MAX_VALUE));
                if(change.changed())SocialNotifications.changed(d,actor,change.peerUserId());
                var result=new JsonObject();result.addProperty("blocked",change.blocked());return result;
            }catch(BlockException e){throw mapped(d,c,e);}
        });
    }
    private static int actor(ClientConnection c)throws ProtocolException{Integer id=c.userId();if(id==null)throw new ProtocolException("UNAUTHENTICATED","Vui lòng đăng nhập.");return id;}
    private static ProtocolException mapped(Dispatcher d,ClientConnection c,BlockException e){
        if(e.code()==BlockException.Code.SESSION_REVOKED)d.registry().revoke(c,"ACCOUNT_UNAVAILABLE");return new ProtocolException(e.code().name(),e.getMessage());
    }
    private static String text(JsonObject p,String key)throws ProtocolException{
        var v=p.get(key);if(v==null||v.isJsonNull())return null;if(!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isString())throw invalid();return v.getAsString();
    }
    private static int number(JsonObject p,String key,int max)throws ProtocolException{
        var v=p.get(key);if(v==null||!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isNumber()||!v.getAsString().matches("[1-9][0-9]{0,9}"))throw invalid();
        try{int value=Integer.parseInt(v.getAsString());if(value>max)throw invalid();return value;}catch(NumberFormatException e){throw invalid();}
    }
    private static int size(JsonObject p)throws ProtocolException{return p.has("pageSize")?number(p,"pageSize",100):50;}
    private static ProtocolException invalid(){return new ProtocolException("VALIDATION_ERROR","Người dùng hoặc bộ lọc không hợp lệ.");}
}
