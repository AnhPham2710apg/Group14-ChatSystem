package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;

/** Refresh signals after commit, shared by friendship and blocking handlers. */
final class SocialNotifications {
    private SocialNotifications() {}
    static void changed(Dispatcher dispatcher,int a,int b){notify(dispatcher,a,b);notify(dispatcher,b,a);}
    private static void notify(Dispatcher dispatcher,int user,int peer){
        var event=new JsonObject();event.addProperty("peerUserId",peer);event.addProperty("relationState","REFRESH_REQUIRED");
        for(var connection:dispatcher.registry().connectionsOf(user)){
            // Never wait behind another socket's AUTH writer while holding this handler's read lock.
            var lock=connection.dispatchLock(false);if(!lock.tryLock())continue;
            try{
                if(!connection.isClosed()&&Integer.valueOf(user).equals(connection.userId())&&dispatcher.validSession(connection))
                    connection.send(Protocol.event("FRIENDS.CHANGED",event));
            }catch(Exception failure){System.err.println("[WARN] FRIENDS.CHANGED notification skipped; next read will refresh.");}
            finally{lock.unlock();}
        }
    }
}
