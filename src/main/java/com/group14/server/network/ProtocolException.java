package com.group14.server.network;

/** Loi tra ve client theo bang ma loi contract V2 muc 8. message phai an toan de hien thi. */
public class ProtocolException extends Exception {
    private final String code;
    private final java.util.Map<String, String> fieldErrors;

    public ProtocolException(String code, String message) {
        this(code, message, java.util.Map.of());
    }

    public ProtocolException(String code, String message, java.util.Map<String, String> fieldErrors) {
        super(message);
        this.code = code;
        this.fieldErrors = java.util.Map.copyOf(fieldErrors);
    }

    public String code() {
        return code;
    }

    public java.util.Map<String, String> fieldErrors() { return fieldErrors; }
}
