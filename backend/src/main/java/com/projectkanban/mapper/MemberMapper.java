package com.projectkanban.mapper;

import com.projectkanban.dto.member.MemberDto;
import com.projectkanban.entity.ProjectMember;

/** Membership row -> API DTO (privacy-aware: email only when allowed). */
public final class MemberMapper {

    private MemberMapper() {
    }

    /**
     * @param viewerId the user requesting the roster — they always see their
     *                 own email; everyone else's email is visible only when
     *                 the member's showEmail flag is on.
     */
    public static MemberDto toDto(ProjectMember membership, Long viewerId) {
        boolean emailVisible = !Boolean.FALSE.equals(membership.getUser().getShowEmail())
                || membership.getUser().getId().equals(viewerId);
        return new MemberDto(
                membership.getId(),
                membership.getUser().getId(),
                membership.getUser().getUsername(),
                membership.getUser().getFullName(),
                emailVisible ? membership.getUser().getEmail() : null,
                membership.getRole(),
                membership.getJoinedAt());
    }
}
