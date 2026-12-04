package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.models.SocialDirectory;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.social.SocialDirectoryService;
import java.util.Set;
import java.util.concurrent.*;

/** First/last socket refresh hints, using exactly the directory's proof and friendship predicate. */
public final class PresencePublisher implements AutoCloseable {
    private final Dispatcher dispatcher;
    private final SocialDirectoryService directory;
    private final ArrayBlockingQueue<Integer> changes=new ArrayBlockingQueue<>(1024);
    private final Set<Integer> pending=ConcurrentHashMap.newKeySet();
    private final Thread worker;
    private volatile boolean closed;
    public PresencePublisher(Dispatcher dispatcher,JdbcDatabase database){
        this.dispatcher=dispatcher;directory=new SocialDirectoryService(database);
        worker=Thread.ofVirtual().name("social-presence").start(this::run);
        dispatcher.registry().onMembershipChange(this::signal);
    }
    private void signal(int user){
        if(!closed && pending.add(user) && !changes.offer(user))pending.remove(user);
    }
    private void run(){
        try {
            while(!closed){int subject=changes.take();pending.remove(subject);publish(subject);}
        }catch(InterruptedException e){Thread.currentThread().interrupt();}
    }
    private void publish(int subject){
        var versions=dispatcher.registry().authenticatedVersions();
        for(int viewer:versions.keySet()){
            if(viewer==subject || closed)continue;
            for(var connection:dispatcher.registry().connectionsOf(viewer)){
                long version=connection.authVersion();
                try {
                    SocialDirectory.User friend=null;String cursor=null;
                    do {
                        var page=directory.list(viewer,version,SocialDirectory.Kind.FRIENDS,"",false,cursor,100,versions);
                        for(var person:page.items())if(person.userId()==subject){friend=person;break;}
                        cursor=page.nextCursor();
                        if(!page.items().isEmpty() && page.items().getLast().userId()>subject)break;
                    }while(friend==null && cursor!=null && !closed);
                    if(friend==null)continue;
                    // Do not wait behind another connection's AUTH writer or hold DB locks while sending.
                    var lock=connection.dispatchLock(false);if(!lock.tryLock())continue;
                    try {
                        if(!closed && Integer.valueOf(viewer).equals(connection.userId()) && connection.authVersion()==version && dispatcher.validSession(connection)){
                            var payload=new JsonObject();payload.addProperty("userId",subject);payload.addProperty("online",friend.online());
                            connection.send(Protocol.event("PRESENCE.CHANGED",payload));
                        }
                    }finally{lock.unlock();}
                }catch(Exception unavailable){System.err.println("[WARN] Presence refresh skipped; directory remains authoritative.");}
            }
        }
    }
    @Override public void close(){closed=true;dispatcher.registry().onMembershipChange(ignored->{});worker.interrupt();changes.clear();pending.clear();}
}
