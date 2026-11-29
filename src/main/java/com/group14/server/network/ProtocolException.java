package com.group14.server.network;

/** Loi tra ve client theo bang ma loi contract V2 muc 8. message phai an toan de hien thi. */
public class ProtocolException extends Exception {
    private final String code;

    public ProtocolException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
