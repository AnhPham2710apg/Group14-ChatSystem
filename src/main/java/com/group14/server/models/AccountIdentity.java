package com.group14.server.models;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Account information safe to map to the authenticated user's protocol profile. */
public record AccountIdentity(int userId, String username, String fullName, String email,
                              String address, LocalDate dob, String gender, String status,
                              String role, OffsetDateTime createdAt) {
}
