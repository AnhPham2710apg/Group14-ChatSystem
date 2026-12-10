package com.group14.server.network;

import com.google.gson.*;
import com.group14.common.protocol.Protocol;
import com.group14.server.services.llm.*;
import java.util.*;

public final class LlmHandlers {
    private LlmHandlers() {}
    public static Dispatcher install(Dispatcher dispatcher,LlmService service) {
        for(String action:List.of("LLM.CONTEXT","LLM.REWRITE","LLM.SUGGEST")) dispatcher.on(action,(c,p)->{
            Set<String> allowed=action.equals("LLM.CONTEXT")?Set.of("conversationId"):
                Set.of("conversationId","draft","style","contextMessageIds","consent");
            if(!allowed.containsAll(p.keySet()))throw invalid();
            long conversation=number(p.get("conversationId"));
            Integer actor=c.userId();if(actor==null)throw new ProtocolException("UNAUTHENTICATED","Vui lòng đăng nhập.");
            try {
                var result=new JsonObject();
                if(action.equals("LLM.CONTEXT"))result.add("messages",Protocol.GSON.toJsonTree(service.preview(actor,c.authVersion(),conversation)));
                else {
                    var consent=p.get("consent");
                    if(consent==null || !consent.isJsonPrimitive() || !consent.getAsJsonPrimitive().isBoolean())throw invalid();
                    var ids=new ArrayList<Long>(); var raw=p.get("contextMessageIds");
                    if(raw!=null){if(!raw.isJsonArray() || raw.getAsJsonArray().size()>10)throw invalid();for(var value:raw.getAsJsonArray())ids.add(number(value));}
                    String output=service.generate(actor,c.authVersion(),conversation,text(p,"draft",""),text(p,"style","NEUTRAL"),
                        ids,consent.getAsBoolean(),action.equals("LLM.REWRITE"));
                    if(action.equals("LLM.REWRITE"))result.addProperty("rewrittenText",output);
                    else result.add("suggestions",Protocol.GSON.toJsonTree(List.of(output)));
                }
                return result;
            }catch(LlmException e){
                if(e.code().equals("SESSION_REVOKED"))dispatcher.registry().revoke(c,"ACCOUNT_UNAVAILABLE");
                throw new ProtocolException(e.code(),e.getMessage());
            }catch(java.sql.SQLException e){throw e;}
            catch(ProtocolException e){throw e;}
            catch(Exception e){throw new ProtocolException("DEPENDENCY_UNAVAILABLE","Dịch vụ AI chưa sẵn sàng. Bản nháp được giữ nguyên.");}
        });
        return dispatcher;
    }
    private static long number(JsonElement v)throws ProtocolException {
        if(v==null || !v.isJsonPrimitive() || !v.getAsJsonPrimitive().isNumber() || !v.getAsString().matches("[1-9][0-9]{0,18}"))throw invalid();
        try{return Long.parseLong(v.getAsString());}catch(NumberFormatException e){throw invalid();}
    }
    private static String text(JsonObject p,String key,String fallback)throws ProtocolException {
        var v=p.get(key);if(v==null)return fallback;
        if(!v.isJsonPrimitive() || !v.getAsJsonPrimitive().isString())throw invalid();return v.getAsString();
    }
    private static ProtocolException invalid(){return new ProtocolException("VALIDATION_ERROR","Yêu cầu AI không hợp lệ.");}
}
