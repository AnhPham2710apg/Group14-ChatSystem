package com.group14.server.services.account;

import java.time.LocalDate;

/** Only the editable profile fields, actor comes from the authenticated socket. */
public record ProfileUpdateRequest(String fullName, String email, String address, LocalDate dob, String gender) {
    @Override public String toString() { return "ProfileUpdateRequest[redacted]"; }
}
