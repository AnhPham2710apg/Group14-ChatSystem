package com.group14.server.services.account;

public record LoginRequest(String username, String password) {
    @Override
    public String toString() {
        return "LoginRequest[redacted]";
    }
}
