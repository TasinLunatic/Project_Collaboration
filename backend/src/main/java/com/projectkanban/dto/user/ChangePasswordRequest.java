package com.projectkanban.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Password change: the current password must be verified before the update. */
public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required")
        String currentPassword,

        @NotBlank(message = "New password is required")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,64}$",
                message = "New password must be 8-64 characters with at least one uppercase, "
                        + "one lowercase and one digit")
        String newPassword,

        @NotBlank(message = "Confirm password is required")
        String confirmPassword) {
}
