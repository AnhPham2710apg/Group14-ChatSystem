package com.group14.server.services.account;

import java.util.Map;

/** Safe service errors which a protocol handler can translate without exposing JDBC details. */
public final class RegistrationException extends Exception {
    public enum Code { VALIDATION_ERROR, CONFLICT }

    private final Code code;
    private final Map<String, String> fieldErrors;

    public RegistrationException(Code code, String message, Map<String, String> fieldErrors) {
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
