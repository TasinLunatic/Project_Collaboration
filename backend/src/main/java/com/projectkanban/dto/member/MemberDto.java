package com.projectkanban.dto.member;

import com.projectkanban.entity.ProjectRole;

import java.time.LocalDateTime;

/** One membership row: who, in which role, since when. */
public record MemberDto(
        Long id,
        Long userId,
        String username,
        String fullName,
        ProjectRole role,
        LocalDateTime joinedAt) {
}
