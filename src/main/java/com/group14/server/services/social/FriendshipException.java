package com.group14.server.services.social;

public final class FriendshipException extends RuntimeException {
    public enum Code { VALIDATION_ERROR, SESSION_REVOKED, FORBIDDEN, NOT_FOUND, CONFLICT }
    private final Code code;
    public FriendshipException(Code code,String message){super(message);this.code=code;}
    public Code code(){return code;}
}
