package com.group14.server.services.account;

public record PasswordChangeRequest(String currentPassword, String newPassword) {
    @Override public String toString() { return "PasswordChangeRequest[redacted]"; }
}
