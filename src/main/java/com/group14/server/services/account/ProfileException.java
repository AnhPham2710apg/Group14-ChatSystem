package com.group14.server.services.account;

import java.util.Map;

public final class ProfileException extends RuntimeException {
    public enum Code { VALIDATION_ERROR, CONFLICT, SESSION_REVOKED }
    private final Code code;
    private final Map<String,String> fieldErrors;
    public ProfileException(Code code, String message, Map<String,String> fieldErrors) {
        super(message); this.code=code; this.fieldErrors=Map.copyOf(fieldErrors);
    }
    public Code code() { return code; }
    public Map<String,String> fieldErrors() { return fieldErrors; }
}
