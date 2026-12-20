package com.projectkanban.dto.auth;

/** Minimal public user info embedded in auth responses and listings. */
public record UserSummaryDto(
        Long id,
        String username,
        String fullName) {
}
