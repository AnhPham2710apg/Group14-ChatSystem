package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.models.FriendshipChange;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.social.*;
import java.sql.SQLException;
import java.util.Set;

public final class FriendshipHandlers {
    private FriendshipHandlers() {}
    @FunctionalInterface private interface Operation {
        FriendshipChange run(int actor,long version,int target) throws SQLException;
    }
    public static Dispatcher install(Dispatcher dispatcher,JdbcDatabase database){
        var service=new FriendshipService(database);
        register(dispatcher,"FRIEND_REQUESTS.SEND","targetUserId",false,service::send);
        register(dispatcher,"FRIEND_REQUESTS.ACCEPT","friendshipId",false,service::accept);
        register(dispatcher,"FRIEND_REQUESTS.REJECT","friendshipId",true,service::reject);
        register(dispatcher,"FRIENDS.REMOVE","targetUserId",true,service::remove);
        return dispatcher;
    }
    private static void register(Dispatcher dispatcher,String action,String field,boolean removal,Operation operation){
        dispatcher.on(action,(connection,payload)->{
            if(!payload.keySet().equals(Set.of(field)))throw invalid();
            var value=payload.get(field);
            if(value==null||!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isNumber()
                    ||!value.getAsString().matches("[1-9][0-9]{0,9}"))throw invalid();
            int id;
            try{id=Integer.parseInt(value.getAsString());}catch(NumberFormatException e){throw invalid();}
            Integer actor=connection.userId();if(actor==null)throw new ProtocolException("UNAUTHENTICATED","Vui lòng đăng nhập.");
            try{
                var change=operation.run(actor,connection.authVersion(),id); // Already committed.
                if(change.changed()){
                    notify(dispatcher,actor,change.peerUserId());notify(dispatcher,change.peerUserId(),actor);
                }
                var result=new JsonObject();
                if(removal)result.addProperty("removed",true);
                else {result.addProperty("friendshipId",change.friendshipId());result.addProperty("relationship",change.relationship());result.addProperty("changed",change.changed());}
                return result;
            }catch(FriendshipException e){
                if(e.code()==FriendshipException.Code.SESSION_REVOKED)dispatcher.registry().revoke(connection,"ACCOUNT_UNAVAILABLE");
                throw new ProtocolException(e.code().name(),e.getMessage());
            }
        });
    }
    private static void notify(Dispatcher dispatcher,int user,int peer){
        var event=new JsonObject();event.addProperty("peerUserId",peer);
        // Refresh signal, not an ordering-sensitive cached relationship value.
        event.addProperty("relationState","REFRESH_REQUIRED");
        for(var connection:dispatcher.registry().connectionsOf(user)){
            // Do not wait for another socket's AUTH writer while holding this handler's read lock.
            // A login/logout in progress will reload its view; delivery is best effort after commit.
            var lock=connection.dispatchLock(false);
            if(!lock.tryLock())continue;
            try{
                if(!connection.isClosed()&&Integer.valueOf(user).equals(connection.userId())&&dispatcher.validSession(connection))
                    connection.send(Protocol.event("FRIENDS.CHANGED",event));
            }catch(Exception failure){
                // A committed mutation must not become a false failed write due to notification I/O.
                System.err.println("[WARN] FRIENDS.CHANGED notification skipped; next read will refresh.");
            }finally{lock.unlock();}
        }
    }
    private static ProtocolException invalid(){return new ProtocolException("VALIDATION_ERROR","Mã người dùng/lời mời hoặc trường dữ liệu không hợp lệ.");}
}
