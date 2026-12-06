package com.group14.user.services;

import com.google.gson.*;
import com.group14.common.protocol.Protocol;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Group management only; chat/nonce/history remain owned by ChatClient. */
public final class GroupClient {
    public record Group(int groupId,String name,boolean encrypted,OffsetDateTime closedAt,String conversationId){@Override public String toString(){return name;}}
    public record Member(int userId,String username,String fullName,String role,String status,boolean deleted){
        @Override public String toString(){return fullName+" (@"+username+") · "+role;}
        public boolean active(){return !deleted&&"ACTIVE".equals(status);}
    }
    public record GroupDetail(Group group,List<Member> members){public GroupDetail{members=List.copyOf(members);}}
    public record Page<T>(List<T> items,String nextCursor){public Page{items=List.copyOf(items);}}
    private final AccountClient account;
    public GroupClient(AccountClient account){this.account=account;}
    private static JsonObject payload(int id){var p=new JsonObject();p.addProperty("groupId",id);return p;}
    private static JsonArray ids(List<Integer> members){var p=new JsonArray();members.forEach(p::add);return p;}
    public CompletableFuture<Page<Group>> groups(String cursor){var p=new JsonObject();if(cursor!=null)p.addProperty("cursor",cursor);return account.request("GROUPS.LIST",p).thenApply(r->{var out=new ArrayList<Group>();r.getAsJsonArray("items").forEach(e->out.add(Protocol.GSON.fromJson(e,Group.class)));return new Page<>(out,r.get("nextCursor").isJsonNull()?null:r.get("nextCursor").getAsString());});}
    public CompletableFuture<GroupDetail> group(int id){return account.request("GROUPS.GET",payload(id)).thenApply(r->Protocol.GSON.fromJson(r,GroupDetail.class));}
    public CompletableFuture<Group> createGroup(String name,List<Integer> members){var p=new JsonObject();p.addProperty("name",name);p.add("memberUserIds",ids(members));return account.request("GROUPS.CREATE",p).thenApply(r->Protocol.GSON.fromJson(r.get("group"),Group.class));}
    public CompletableFuture<JsonObject> renameGroup(int id,String name){var p=payload(id);p.addProperty("name",name);return account.request("GROUPS.RENAME",p);}
    public CompletableFuture<JsonObject> addMembers(int id,List<Integer> members){var p=payload(id);p.add("memberUserIds",ids(members));return account.request("GROUPS.ADD_MEMBERS",p);}
    public CompletableFuture<JsonObject> removeMember(int id,int user){var p=payload(id);p.addProperty("targetUserId",user);return account.request("GROUPS.REMOVE_MEMBER",p);}
    public CompletableFuture<JsonObject> setRole(int id,int user,String role){var p=payload(id);p.addProperty("targetUserId",user);p.addProperty("role",role);return account.request("GROUPS.SET_ROLE",p);}
    public CompletableFuture<JsonObject> leaveGroup(int id,Integer successor){var p=payload(id);if(successor!=null)p.addProperty("successorUserId",successor);return account.request("GROUPS.LEAVE",p);}
}
