package com.projectkanban.dto.auth;

/** One social sign-in provider and whether it is enabled on this server. */
public record SocialProviderDto(
        String id,
        String name,
        boolean enabled,
        String note) {
}
