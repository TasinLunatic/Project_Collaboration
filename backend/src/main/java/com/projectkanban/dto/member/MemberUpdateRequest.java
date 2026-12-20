package com.projectkanban.dto.member;

import com.projectkanban.entity.ProjectRole;
import jakarta.validation.constraints.NotNull;

/**
 * Role-change payload. Promoting a member to TEAM_LEADER is the leadership
 * transfer mechanism; the last remaining leader cannot be demoted.
 */
public record MemberUpdateRequest(
        @NotNull(message = "Role is required")
        ProjectRole role) {
}
