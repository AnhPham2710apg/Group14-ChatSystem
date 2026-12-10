package com.group14.server.services.social;

public final class BlockException extends RuntimeException {
    public enum Code { VALIDATION_ERROR, SESSION_REVOKED, FORBIDDEN }
    private final Code code;
    public BlockException(Code code,String message){super(message);this.code=code;}
    public Code code(){return code;}
}
