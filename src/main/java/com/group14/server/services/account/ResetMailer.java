package com.group14.server.services.account;

/** Synchronous server-side dependency; caller must hold no DB connection or transaction. */
@FunctionalInterface
public interface ResetMailer {
    void send(String recipient, String generatedPassword) throws Exception;
}
