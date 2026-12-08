package com.group14.server.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

final class KeyFields {
    private KeyFields() {}

    static UUID uuid(JsonObject payload, String field) throws ProtocolException {
        var value = string(payload, field);
        try {
            UUID id = UUID.fromString(value);
            if (id.toString().equals(value)) {
                return id;
            }
        } catch (IllegalArgumentException invalid) {
            // UUID.fromString also accepts some noncanonical strings; compare the round trip above.
        }
        throw invalid(field, "Cần UUID đúng định dạng.");
    }

    static byte[] binary(JsonObject payload, String field, int length) throws ProtocolException {
        var value = string(payload, field);
        if (value.length() == 4 * ((length + 2) / 3)) {
            try {
                byte[] decoded = Base64.getDecoder().decode(value);
                if (decoded.length == length && Base64.getEncoder().encodeToString(decoded).equals(value)) {
                    return decoded;
                }
            } catch (IllegalArgumentException invalid) {
                // Decoder rejected the input.
            }
        }
        throw invalid(field, "Cần Base64 chuẩn của " + length + " byte.");
    }

    static JsonArray array(JsonObject payload, String field, int min) throws ProtocolException {
        var value = payload.get(field);
        if (value == null || !value.isJsonArray()
                || value.getAsJsonArray().size() < min || value.getAsJsonArray().size() > 100) {
            throw invalid(field, "Danh sách phải có từ " + min + " đến 100 phần tử.");
        }
        return value.getAsJsonArray();
    }

    static ProtocolException invalid(String field, String message) {
        return new ProtocolException("VALIDATION_ERROR", "Dữ liệu khóa không hợp lệ.", Map.of(field, message));
    }

    private static String string(JsonObject payload, String field) throws ProtocolException {
        var value = payload.get(field);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw invalid(field, "Cần giá trị dạng chuỗi.");
        }
        return value.getAsString();
    }
}
