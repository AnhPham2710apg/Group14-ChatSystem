package com.group14.server.services.llm;
public final class LlmException extends RuntimeException {
    private final String code;
    public LlmException(String code,String message) { super(message); this.code=code; }
    public String code() { return code; }
}
