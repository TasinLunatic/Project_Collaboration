package com.projectkanban.service;

import com.projectkanban.dto.project.TaskStatsDto;
import com.projectkanban.dto.statistics.DashboardStatisticsDto;
import com.projectkanban.dto.statistics.MemberWorkloadDto;
import com.projectkanban.dto.statistics.ProjectStatsEntryDto;
import com.projectkanban.dto.statistics.ProjectStatisticsDto;
import com.projectkanban.entity.Project;
import com.projectkanban.entity.ProjectMember;
import com.projectkanban.entity.ProjectRole;
import com.projectkanban.entity.Task;
import com.projectkanban.entity.TaskStatus;
import com.projectkanban.exception.NotFoundException;
import com.projectkanban.repository.ProjectMemberRepository;
import com.projectkanban.repository.ProjectRepository;
import com.projectkanban.repository.TaskRepository;
import com.projectkanban.util.OverdueCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Live statistics — every number is computed from the tasks/members tables at
 * request time (nothing stored, nothing hardcoded) and scoped to the caller's
 * projects via the membership checks.
 */
@Service
public class StatisticsService {

    private final TaskRepository taskRepository;
    private final ProjectMemberRepository memberRepository;
    private final ProjectRepository projectRepository;
    private final PermissionService permissionService;
    private final TaskStatisticsHelper statisticsHelper;
    private final Clock clock;

    public StatisticsService(TaskRepository taskRepository,
                             ProjectMemberRepository memberRepository,
                             ProjectRepository projectRepository,
                             PermissionService permissionService,
                             TaskStatisticsHelper statisticsHelper,
                             Clock clock) {
        this.taskRepository = taskRepository;
        this.memberRepository = memberRepository;
        this.projectRepository = projectRepository;
        this.permissionService = permissionService;
        this.statisticsHelper = statisticsHelper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ProjectStatisticsDto projectStatistics(Long projectId, Long userId) {
        permissionService.requireParticipant(projectId, userId);
        Project project = requireProject(projectId);
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        List<ProjectMember> members = memberRepository.findByProjectId(projectId);

        return new ProjectStatisticsDto(
                projectId,
                project.getName(),
                statisticsHelper.compute(projectId),
                distributionOf(tasks),
                workloadOf(members, tasks));
    }

    @Transactional(readOnly = true)
    public Map<TaskStatus, Long> taskStatusDistribution(Long projectId, Long userId) {
        permissionService.requireParticipant(projectId, userId);
        return distributionOf(taskRepository.findByProjectId(projectId));
    }

    @Transactional(readOnly = true)
    public List<MemberWorkloadDto> memberWorkload(Long projectId, Long userId) {
        permissionService.requireParticipant(projectId, userId);
        return workloadOf(memberRepository.findByProjectId(projectId),
                taskRepository.findByProjectId(projectId));
    }

    /**
     * Aggregated dashboard numbers over every project the user participates
     * in — regardless of role, but never beyond their memberships.
     */
    @Transactional(readOnly = true)
    public DashboardStatisticsDto dashboardStatistics(Long userId) {
        List<ProjectMember> memberships = memberRepository.findByUserId(userId);
        List<Long> projectIds = memberships.stream()
                .map(m -> m.getProject().getId()).toList();

        List<Task> tasks = projectIds.isEmpty()
                ? List.of()
                : taskRepository.findByProjectIdIn(projectIds);

        LocalDate today = LocalDate.now(clock);
        long totalTasks = tasks.size();
        long completed = tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        long inProgress = tasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
        long todo = tasks.stream().filter(t -> t.getStatus() == TaskStatus.TODO).count();
        long overdue = tasks.stream()
                .filter(t -> OverdueCalculator.isOverdue(t.getDueDate(), t.getStatus(), today))
                .count();
        double completionRate = totalTasks == 0
                ? 0.0
                : Math.round(completed * 1000.0 / totalTasks) / 10.0;

        List<ProjectStatsEntryDto> projectEntries = memberships.stream()
                .sorted(Comparator.comparing(m -> m.getProject().getCreatedAt(),
                        Comparator.reverseOrder()))
                .map(m -> new ProjectStatsEntryDto(
                        m.getProject().getId(),
                        m.getProject().getName(),
                        statisticsHelper.compute(m.getProject().getId())))
                .toList();

        return new DashboardStatisticsDto(
                projectIds.size(), totalTasks, completed, inProgress, todo, overdue,
                completionRate, distributionOf(tasks), projectEntries);
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    /**
     * Always returns all three statuses (0 when empty) so charts render
     * consistently even for empty projects.
     */
    private Map<TaskStatus, Long> distributionOf(List<Task> tasks) {
        Map<TaskStatus, Long> distribution = new LinkedHashMap<>();
        distribution.put(TaskStatus.TODO, 0L);
        distribution.put(TaskStatus.IN_PROGRESS, 0L);
        distribution.put(TaskStatus.COMPLETED, 0L);
        tasks.forEach(task -> distribution.merge(task.getStatus(), 1L, Long::sum));
        return distribution;
    }

    /**
     * Per-member workload. Advisors are excluded (tasks can never be
     * assigned to them); members without tasks appear with zeros.
     */
    private List<MemberWorkloadDto> workloadOf(List<ProjectMember> members, List<Task> tasks) {
        LocalDate today = LocalDate.now(clock);
        return members.stream()
                .filter(m -> m.getRole() != ProjectRole.FACULTY_ADVISOR)
                .map(m -> {
                    List<Task> mine = tasks.stream()
                            .filter(t -> t.getAssignedTo() != null
                                    && t.getAssignedTo().getId().equals(m.getUser().getId()))
                            .toList();
                    long completed = mine.stream()
                            .filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
                    long inProgress = mine.stream()
                            .filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
                    long todo = mine.stream()
                            .filter(t -> t.getStatus() == TaskStatus.TODO).count();
                    long overdue = mine.stream()
                            .filter(t -> OverdueCalculator.isOverdue(
                                    t.getDueDate(), t.getStatus(), today))
                            .count();
                    return new MemberWorkloadDto(
                            m.getUser().getId(),
                            m.getUser().getUsername(),
                            m.getUser().getFullName(),
                            m.getRole(),
                            mine.size(), completed, inProgress, todo, overdue);
                })
                .sorted(Comparator.comparing(MemberWorkloadDto::fullName))
                .toList();
    }

    private Project requireProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));
    }
}
