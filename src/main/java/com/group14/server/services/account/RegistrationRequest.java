package com.group14.server.services.account;

import java.time.LocalDate;

/** Input to the registration service; role and account state are assigned by the server. */
public record RegistrationRequest(String username, String password, String fullName, String email,
                                  String address, LocalDate dob, String gender) {
    @Override
    public String toString() {
        return "RegistrationRequest[redacted]";
    }
}
