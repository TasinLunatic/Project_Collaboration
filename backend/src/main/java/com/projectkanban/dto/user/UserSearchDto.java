package com.projectkanban.dto.user;

/** Minimal user info returned by the "add member" search box. */
public record UserSearchDto(
        Long id,
        String username,
        String fullName) {
}
