package com.projectkanban.dto.statistics;

import com.projectkanban.entity.ProjectRole;

/**
 * Workload of one team member: how many tasks they hold in each state.
 * Advisors are excluded (they cannot be assigned tasks).
 */
public record MemberWorkloadDto(
        Long userId,
        String username,
        String fullName,
        ProjectRole role,
        long total,
        long completed,
        long inProgress,
        long todo,
        long overdue) {
}
