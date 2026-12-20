package com.projectkanban.dto.auth;

/** Returned by register (auto-login) and login. */
public record AuthResponse(
        String token,
        UserSummaryDto user) {
}
