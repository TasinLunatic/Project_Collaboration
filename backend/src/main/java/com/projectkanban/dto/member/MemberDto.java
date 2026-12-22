package com.projectkanban.dto.member;

import com.projectkanban.entity.ProjectRole;

import java.time.LocalDateTime;

/**
 * One membership row: who, in which role, since when.
 * The email is included ONLY when the member's privacy setting allows it
 * (or when the viewer IS that member) — null means hidden.
 */
public record MemberDto(
        Long id,
        Long userId,
        String username,
        String fullName,
        String email,
        ProjectRole role,
        LocalDateTime joinedAt) {
}
