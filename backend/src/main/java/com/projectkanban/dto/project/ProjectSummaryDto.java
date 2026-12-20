package com.projectkanban.dto.project;

import com.projectkanban.entity.ProjectRole;
import com.projectkanban.entity.ProjectStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Project list item: project facts + the CURRENT user's role in it + light
 * team info + task stats. Statistics are always scoped to the caller's
 * projects (computed server-side, per user).
 */
public record ProjectSummaryDto(
        Long id,
        String name,
        String description,
        LocalDate startDate,
        LocalDate deadline,
        ProjectStatus status,
        String category,
        ProjectRole myRole,
        String leaderName,
        List<String> advisorNames,
        long memberCount,
        TaskStatsDto tasks,
        LocalDateTime createdAt) {
}
