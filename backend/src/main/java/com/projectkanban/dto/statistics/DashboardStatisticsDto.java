package com.projectkanban.dto.statistics;

import com.projectkanban.entity.TaskStatus;

import java.util.List;
import java.util.Map;

/**
 * Overview numbers for the dashboard — aggregated ONLY over the projects the
 * current user participates in (leader: their projects, member: their
 * projects, advisor: advised projects). No cross-user leakage.
 */
public record DashboardStatisticsDto(
        long totalProjects,
        long totalTasks,
        long completedTasks,
        long inProgressTasks,
        long todoTasks,
        long overdueTasks,
        double completionRate,
        Map<TaskStatus, Long> statusDistribution,
        List<ProjectStatsEntryDto> projects) {
}
