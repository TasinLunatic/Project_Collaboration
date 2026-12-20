package com.projectkanban.dto.statistics;

import com.projectkanban.dto.project.TaskStatsDto;

/** One project's stats inside the dashboard aggregate. */
public record ProjectStatsEntryDto(
        Long projectId,
        String projectName,
        TaskStatsDto tasks) {
}
