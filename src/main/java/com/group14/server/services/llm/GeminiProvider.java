package com.group14.server.services.llm;

import com.google.gson.*;
import com.group14.common.config.AppConfig;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.Flow;
import java.io.ByteArrayOutputStream;

/** Configured REST adapter; keys are headers, never URLs, logs or client payloads. */
public final class GeminiProvider implements LlmProvider {
    private final HttpClient http;
    private final URI endpoint;
    private final String key;
    private final Duration timeout;
    public GeminiProvider(URI endpoint,String key,Duration timeout) {
        if(!"https".equals(endpoint.getScheme()) && !("http".equals(endpoint.getScheme())
            && java.util.Set.of("localhost","127.0.0.1","[::1]").contains(endpoint.getHost())))
            throw new IllegalArgumentException("Provider endpoint requires HTTPS");
        if(endpoint.getUserInfo()!=null || endpoint.getQuery()!=null || endpoint.getFragment()!=null)
            throw new IllegalArgumentException("Provider endpoint must not embed credentials");
        this.endpoint=endpoint; this.key=key; this.timeout=timeout;
        http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
    }
    private static String setting(String env,String property,String fallback) {
        String v=System.getenv(env); return v==null?AppConfig.get(property,fallback):v;
    }
    public static LlmProvider fromConfig() {
        // Secrets enter the Server process via its launcher/secret manager, never a tracked properties file.
        String key=System.getenv("CHAT_LLM_KEY");if(key==null)key="";
        String model=setting("CHAT_LLM_MODEL","llm.api.model","");
        if(key.isBlank() || key.startsWith("YOUR_") || !model.matches("[A-Za-z0-9._-]{1,100}"))
            return prompt -> { throw unavailable(); };
        String path="/v1beta/models/"+model+":generateContent";
        final URI endpoint;
        try { endpoint=URI.create(setting("CHAT_LLM_ENDPOINT","llm.api.endpoint","https://generativelanguage.googleapis.com"+path)); }
        catch(IllegalArgumentException bad){throw new IllegalArgumentException("Gemini endpoint must use the approved Google HTTPS model route.");}
        if(!"https".equalsIgnoreCase(endpoint.getScheme())||!"generativelanguage.googleapis.com".equalsIgnoreCase(endpoint.getHost())
            ||endpoint.getPort()!=-1&&endpoint.getPort()!=443||endpoint.getUserInfo()!=null||endpoint.getQuery()!=null||endpoint.getFragment()!=null||!path.equals(endpoint.getRawPath()))
            throw new IllegalArgumentException("Gemini endpoint must use the approved Google HTTPS model route.");
        return new GeminiProvider(endpoint,key,Duration.ofSeconds(15));
    }
    @Override public String generate(String prompt) throws Exception {
        if(prompt.length()>12000) throw new LlmException("VALIDATION_ERROR","Nội dung AI quá dài.");
        var part=new JsonObject(); part.addProperty("text",prompt);
        var parts=new JsonArray(); parts.add(part);
        var content=new JsonObject(); content.add("parts",parts);
        var contents=new JsonArray(); contents.add(content);
        var body=new JsonObject(); body.add("contents",contents);
        var config=new JsonObject(); config.addProperty("maxOutputTokens",1024); body.add("generationConfig",config);
        var request=HttpRequest.newBuilder(endpoint).timeout(timeout).header("x-goog-api-key",key)
            .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        final HttpResponse<byte[]> response;
        try { response=http.send(request,info -> new LimitedBody()); }
        catch(InterruptedException e) { Thread.currentThread().interrupt(); throw unavailable(); }
        catch(java.io.IOException e) { throw unavailable(); }
        if(response.statusCode()==429) throw new LlmException("RATE_LIMITED","Dịch vụ AI đang giới hạn yêu cầu. Vui lòng thử lại sau.");
        if(response.statusCode()!=200) throw unavailable();
        try {
            var json=JsonParser.parseString(new String(response.body(),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var candidate=json.getAsJsonArray("candidates").get(0).getAsJsonObject();
            if(candidate.has("finishReason") && !java.util.Set.of("STOP","MAX_TOKENS").contains(candidate.get("finishReason").getAsString())) throw unavailable();
            var result=new StringBuilder();
            for(var p:candidate.getAsJsonObject("content").getAsJsonArray("parts")) {
                var o=p.getAsJsonObject(); if(o.has("text") && !(o.has("thought") && o.get("thought").getAsBoolean())) result.append(o.get("text").getAsString());
            }
            if(result.isEmpty() || result.length()>4000) throw unavailable(); return result.toString().strip();
        } catch(RuntimeException invalid) { throw unavailable(); }
    }
    private static LlmException unavailable() { return new LlmException("DEPENDENCY_UNAVAILABLE","Dịch vụ AI chưa sẵn sàng. Bản nháp được giữ nguyên."); }
    private static final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> body=new CompletableFuture<>();
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        private Flow.Subscription subscription;
        public CompletionStage<byte[]> getBody(){return body;}
        public void onSubscribe(Flow.Subscription s){subscription=s;s.request(1);}
        public void onNext(List<ByteBuffer> buffers){
            for(var b:buffers){
                if((long)bytes.size()+b.remaining()>65536){subscription.cancel();body.completeExceptionally(new java.io.IOException("Provider response limit"));return;}
                byte[] chunk=new byte[b.remaining()];b.get(chunk);bytes.writeBytes(chunk);
            }
            subscription.request(1);
        }
        public void onError(Throwable t){body.completeExceptionally(t);}
        public void onComplete(){body.complete(bytes.toByteArray());}
    }
}
