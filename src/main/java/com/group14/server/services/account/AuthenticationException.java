package com.group14.server.services.account;

import java.util.Map;

public final class AuthenticationException extends Exception {
    public enum Code { VALIDATION_ERROR, INVALID_CREDENTIALS }

    private final Code code;
    private final Map<String, String> fieldErrors;

    public AuthenticationException(Code code, String message, Map<String, String> fieldErrors) {
        super(message);
        this.code = code;
        this.fieldErrors = Map.copyOf(fieldErrors);
    }

    public Code code() {
        return code;
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
