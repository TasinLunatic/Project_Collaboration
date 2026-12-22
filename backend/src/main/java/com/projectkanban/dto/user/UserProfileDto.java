package com.projectkanban.dto.user;

import java.time.LocalDateTime;

/** The authenticated user's own profile. Never contains password data. */
public record UserProfileDto(
        Long id,
        String username,
        String fullName,
        String email,
        String phone,
        String jobTitle,
        String department,
        String location,
        String bio,
        String githubUrl,
        String linkedinUrl,
        Boolean showEmail,
        String avatarPath,
        LocalDateTime createdAt) {
}
