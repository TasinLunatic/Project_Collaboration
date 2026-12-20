package com.projectkanban.dto.auth;

import jakarta.validation.constraints.NotBlank;

/** Login accepts the username OR the email address in the username field. */
public record LoginRequest(
        @NotBlank(message = "Username or email is required")
        String username,

        @NotBlank(message = "Password is required")
        String password) {
}
