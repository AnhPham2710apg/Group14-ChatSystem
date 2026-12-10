package com.group14.server.network;

import com.google.gson.JsonObject;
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
                    SocialNotifications.changed(dispatcher,actor,change.peerUserId());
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
    private static ProtocolException invalid(){return new ProtocolException("VALIDATION_ERROR","Mã người dùng/lời mời hoặc trường dữ liệu không hợp lệ.");}
}
