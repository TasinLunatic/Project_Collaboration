package com.projectkanban.dto.project;

/**
 * Task counts for one project. All values are computed from the tasks table —
 * nothing here is stored (no duplicated/derived data in the database).
 */
public record TaskStatsDto(
        long total,
        long todo,
        long inProgress,
        long completed,
        long overdue,
        double completionRate) {
}
