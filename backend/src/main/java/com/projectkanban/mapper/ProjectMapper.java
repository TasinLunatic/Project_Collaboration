package com.projectkanban.mapper;

import com.projectkanban.dto.auth.UserSummaryDto;
import com.projectkanban.dto.member.MemberDto;
import com.projectkanban.dto.project.ProjectResponse;
import com.projectkanban.dto.project.ProjectSummaryDto;
import com.projectkanban.dto.project.TaskStatsDto;
import com.projectkanban.entity.Project;
import com.projectkanban.entity.ProjectRole;

import java.util.List;

/** Assembles project DTOs from entity + precomputed team/stats data. */
public final class ProjectMapper {

    private ProjectMapper() {
    }

    public static ProjectSummaryDto toSummary(Project project,
                                              ProjectRole myRole,
                                              String leaderName,
                                              List<String> advisorNames,
                                              long memberCount,
                                              TaskStatsDto tasks) {
        return new ProjectSummaryDto(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStartDate(),
                project.getDeadline(),
                project.getStatus(),
                project.getCategory(),
                myRole,
                leaderName,
                advisorNames,
                memberCount,
                tasks,
                project.getCreatedAt());
    }

    public static ProjectResponse toResponse(Project project,
                                             UserSummaryDto createdBy,
                                             ProjectRole myRole,
                                             List<MemberDto> members,
                                             MemberDto leader,
                                             List<MemberDto> advisors,
                                             TaskStatsDto tasks) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStartDate(),
                project.getDeadline(),
                project.getStatus(),
                project.getCategory(),
                createdBy,
                myRole,
                members,
                leader,
                advisors,
                tasks,
                project.getCreatedAt(),
                project.getUpdatedAt());
    }
}
