package com.projectkanban.dto.project;

import com.projectkanban.dto.auth.UserSummaryDto;
import com.projectkanban.dto.member.MemberDto;
import com.projectkanban.entity.ProjectRole;
import com.projectkanban.entity.ProjectStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Full project detail for the details page: everything from Part 6.3 of the
 * requirements (name, description, leader, advisor(s), members, dates,
 * status, progress numbers).
 */
public record ProjectResponse(
        Long id,
        String name,
        String description,
        LocalDate startDate,
        LocalDate deadline,
        ProjectStatus status,
        String category,
        UserSummaryDto createdBy,
        ProjectRole myRole,
        List<MemberDto> members,
        MemberDto leader,
        List<MemberDto> advisors,
        TaskStatsDto tasks,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
