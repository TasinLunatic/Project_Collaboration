package com.projectkanban.dto.member;

import com.projectkanban.entity.ProjectRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Add-member payload. Only MEMBER and FACULTY_ADVISOR can be added directly
 * (enforced in the service); leadership is transferred by promoting an
 * existing member through the role-change endpoint.
 */
public record MemberAddRequest(
        @NotBlank(message = "Username or email is required")
        @Size(max = 120, message = "Username or email must be at most 120 characters")
        String usernameOrEmail,

        @NotNull(message = "Role is required")
        ProjectRole role) {
}
