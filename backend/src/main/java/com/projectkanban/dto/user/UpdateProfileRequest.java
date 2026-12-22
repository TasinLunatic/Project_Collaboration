package com.projectkanban.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Editable profile fields (username cannot be changed).
 * Optional fields accept an empty string, which is normalized to null.
 */
public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid address")
        @Size(max = 120, message = "Email must be at most 120 characters")
        String email,

        @Pattern(regexp = "^$|^[+0-9 ()\\-]{5,30}$",
                message = "Phone may contain digits, +, spaces, dashes and parentheses")
        String phone,

        @Size(max = 100, message = "Job title must be at most 100 characters")
        String jobTitle,

        @Size(max = 100, message = "Department must be at most 100 characters")
        String department,

        @Size(max = 100, message = "Location must be at most 100 characters")
        String location,

        @Size(max = 1000, message = "Bio must be at most 1000 characters")
        String bio,

        @Pattern(regexp = "^$|^https?://.+",
                message = "GitHub URL must be a valid http(s) link")
        String githubUrl,

        @Pattern(regexp = "^$|^https?://.+",
                message = "LinkedIn URL must be a valid http(s) link")
        String linkedinUrl,

        /** Optional: when absent, the current value is kept. */
        Boolean showEmail) {
}
