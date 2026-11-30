package com.group14.common.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Envelope V2 (contract muc 3) va Gson dung chung, co adapter java.time theo ISO-8601. */
public final class Protocol {
    public static final int VERSION = 1;

    /** Gson khong serialize duoc java.time tren JDK 21 neu thieu adapter; moi mien dung instance nay. */
    public static final Gson GSON = new GsonBuilder()
            .disableHtmlEscaping()
            .serializeNulls()
            .registerTypeAdapter(LocalDate.class, (JsonSerializer<LocalDate>) (v, t, c) -> new JsonPrimitive(v.toString()))
            .registerTypeAdapter(LocalDate.class, (JsonDeserializer<LocalDate>) (j, t, c) -> LocalDate.parse(j.getAsString()))
            .registerTypeAdapter(Instant.class, (JsonSerializer<Instant>) (v, t, c) -> new JsonPrimitive(v.toString()))
            .registerTypeAdapter(Instant.class, (JsonDeserializer<Instant>) (j, t, c) -> Instant.parse(j.getAsString()))
            .registerTypeAdapter(OffsetDateTime.class, (JsonSerializer<OffsetDateTime>) (v, t, c) ->
                    new JsonPrimitive(v.withOffsetSameInstant(ZoneOffset.UTC).toInstant().toString()))
            .registerTypeAdapter(OffsetDateTime.class, (JsonDeserializer<OffsetDateTime>) (j, t, c) ->
                    OffsetDateTime.parse(j.getAsString()))
            .create();

    private Protocol() {
    }

    public static JsonObject request(String requestId, String action, JsonObject payload) {
        JsonObject o = base("REQUEST", action);
        o.addProperty("requestId", requestId);
        o.add("payload", payload == null ? new JsonObject() : payload);
        return o;
    }

    public static JsonObject ok(String requestId, String action, JsonObject payload) {
        JsonObject o = base("RESPONSE", action);
        o.addProperty("requestId", requestId);
        o.addProperty("success", true);
        o.add("payload", payload == null ? new JsonObject() : payload);
        return o;
    }

    public static JsonObject error(String requestId, String action, String code, String message) {
        JsonObject error = new JsonObject();
        error.addProperty("code", code);
        error.addProperty("message", message);
        JsonObject o = base("RESPONSE", action);
        o.addProperty("requestId", requestId);
        o.addProperty("success", false);
        o.add("error", error);
        return o;
    }

    public static JsonObject event(String action, JsonObject payload) {
        JsonObject o = base("EVENT", action);
        o.add("payload", payload == null ? new JsonObject() : payload);
        return o;
    }

    private static JsonObject base(String type, String action) {
        JsonObject o = new JsonObject();
        o.addProperty("version", VERSION);
        o.addProperty("type", type);
        o.addProperty("action", action);
        return o;
    }
}
