package com.projectkanban.controller;

import com.projectkanban.dto.statistics.DashboardStatisticsDto;
import com.projectkanban.dto.statistics.MemberWorkloadDto;
import com.projectkanban.dto.statistics.ProjectStatisticsDto;
import com.projectkanban.entity.TaskStatus;
import com.projectkanban.service.StatisticsService;
import com.projectkanban.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Analytics endpoints. All statistics are computed live and scoped to the
 * caller's projects (participants only; 404 for outsiders).
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Statistics", description = "Live progress statistics (ECharts data sources)")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/projects/{projectId}/statistics")
    @Operation(summary = "All statistics of one project (participants only)")
    public ProjectStatisticsDto projectStatistics(@PathVariable Long projectId) {
        return statisticsService.projectStatistics(projectId, SecurityUtils.currentUserId());
    }

    @GetMapping("/projects/{projectId}/statistics/task-status")
    @Operation(summary = "Task status distribution (doughnut chart data)")
    public Map<TaskStatus, Long> taskStatusDistribution(@PathVariable Long projectId) {
        return statisticsService.taskStatusDistribution(projectId, SecurityUtils.currentUserId());
    }

    @GetMapping("/projects/{projectId}/statistics/member-workload")
    @Operation(summary = "Workload per team member (bar chart data)")
    public List<MemberWorkloadDto> memberWorkload(@PathVariable Long projectId) {
        return statisticsService.memberWorkload(projectId, SecurityUtils.currentUserId());
    }

    @GetMapping("/dashboard/statistics")
    @Operation(summary = "Aggregated numbers across all my projects")
    public DashboardStatisticsDto dashboardStatistics() {
        return statisticsService.dashboardStatistics(SecurityUtils.currentUserId());
    }
}
