package com.projectkanban.dto.statistics;

import com.projectkanban.dto.project.TaskStatsDto;
import com.projectkanban.entity.TaskStatus;

import java.util.List;
import java.util.Map;

/** All statistics of one project (used by the Analytics tab and the charts). */
public record ProjectStatisticsDto(
        Long projectId,
        String projectName,
        TaskStatsDto tasks,
        Map<TaskStatus, Long> statusDistribution,
        List<MemberWorkloadDto> memberWorkload) {
}
