package com.group14.server.services.social;

public final class SocialDirectoryException extends RuntimeException {
    public enum Code { VALIDATION_ERROR, SESSION_REVOKED }
    private final Code code;
    public SocialDirectoryException(Code code, String message) { super(message); this.code = code; }
    public Code code() { return code; }
}
