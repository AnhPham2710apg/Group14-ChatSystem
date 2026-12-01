package com.group14.server.network;

import com.google.gson.*;
import com.group14.common.protocol.Protocol;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupService;
import java.sql.SQLException;
import java.util.*;

/** Install alongside the authoritative authentication dispatcher when F01/F02/C01 are integrated. */
public final class GroupHandlers {
    private GroupHandlers(){}
    private interface Work{JsonObject apply(int actor,JsonObject payload)throws SQLException;}
    private static void on(Dispatcher d,String name,Set<String> keys,Work work){d.on(name,(c,p)->{if(c.userId()==null)throw new ProtocolException("UNAUTHENTICATED","Vui lòng đăng nhập.");if(!keys.containsAll(p.keySet()))throw new ProtocolException("VALIDATION_ERROR","Trường không hợp lệ.");try{return work.apply(c.userId(),p);}catch(GroupService.Failure e){throw new ProtocolException(e.code(),e.getMessage());}catch(IllegalArgumentException e){throw new ProtocolException("VALIDATION_ERROR","Dữ liệu nhóm không hợp lệ.");}});}
    private static String text(JsonObject p,String k){var v=p.get(k);if(v==null||v.isJsonNull())return null;if(!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isString())throw new IllegalArgumentException();return v.getAsString();}
    private static int id(JsonElement e){if(e==null||!e.isJsonPrimitive()||!e.getAsJsonPrimitive().isNumber())throw new IllegalArgumentException();try{int n=e.getAsBigDecimal().intValueExact();if(n<=0)throw new IllegalArgumentException();return n;}catch(ArithmeticException ex){throw new IllegalArgumentException();}}
    private static JsonObject json(Object o){return Protocol.GSON.toJsonTree(o).getAsJsonObject();}
    private static JsonObject group(com.group14.server.dao.GroupDao.Group g){JsonObject o=new JsonObject();o.add("group",Protocol.GSON.toJsonTree(g));o.addProperty("conversationId",g.conversationId());return o;}
    public static Dispatcher install(Dispatcher d,JdbcDatabase db){var service=new GroupService(db);
        on(d,"GROUPS.CREATE",Set.of("name","memberUserIds","encrypted"),(a,p)->{var arr=p.get("memberUserIds");if(arr==null||!arr.isJsonArray())throw new IllegalArgumentException();var list=new ArrayList<Integer>();for(var e:arr.getAsJsonArray())list.add(id(e));var enc=p.get("encrypted");if(enc!=null&&(!enc.isJsonPrimitive()||!enc.getAsJsonPrimitive().isBoolean()))throw new IllegalArgumentException();return group(service.create(a,text(p,"name"),list,enc!=null&&enc.getAsBoolean()));});
        on(d,"GROUPS.RENAME",Set.of("groupId","name"),(a,p)->group(service.rename(a,id(p.get("groupId")),text(p,"name"))));
        for(boolean admin:new boolean[]{false,true}){String prefix=admin?"ADMIN.GROUPS.":"GROUPS.";on(d,prefix+"GET",Set.of("groupId"),(a,p)->json(service.detail(a,id(p.get("groupId")),admin)));on(d,prefix+"LIST",Set.of("query","sort","cursor","pageSize"),(a,p)->json(service.list(a,admin,text(p,"query"),text(p,"sort"),text(p,"cursor"),p.has("pageSize")?id(p.get("pageSize")):50)));}return d;
    }
}
