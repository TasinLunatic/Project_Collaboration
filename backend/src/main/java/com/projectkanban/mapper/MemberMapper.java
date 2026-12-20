package com.projectkanban.mapper;

import com.projectkanban.dto.member.MemberDto;
import com.projectkanban.entity.ProjectMember;

/** Membership row -> API DTO. */
public final class MemberMapper {

    private MemberMapper() {
    }

    public static MemberDto toDto(ProjectMember membership) {
        return new MemberDto(
                membership.getId(),
                membership.getUser().getId(),
                membership.getUser().getUsername(),
                membership.getUser().getFullName(),
                membership.getRole(),
                membership.getJoinedAt());
    }
}
