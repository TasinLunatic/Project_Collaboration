package com.projectkanban.service;

import com.projectkanban.dto.task.TaskCreateRequest;
import com.projectkanban.dto.task.TaskResponse;
import com.projectkanban.dto.task.TaskStatusUpdateRequest;
import com.projectkanban.dto.task.TaskUpdateRequest;
import com.projectkanban.entity.Project;
import com.projectkanban.entity.ProjectMember;
import com.projectkanban.entity.ProjectRole;
import com.projectkanban.entity.Task;
import com.projectkanban.entity.TaskPriority;
import com.projectkanban.entity.TaskStatus;
import com.projectkanban.entity.User;
import com.projectkanban.exception.BadRequestException;
import com.projectkanban.exception.ForbiddenException;
import com.projectkanban.exception.NotFoundException;
import com.projectkanban.mapper.TaskMapper;
import com.projectkanban.repository.ProjectMemberRepository;
import com.projectkanban.repository.ProjectRepository;
import com.projectkanban.repository.TaskRepository;
import com.projectkanban.repository.UserRepository;
import com.projectkanban.util.OverdueCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Kanban task management.
 *
 * <p>Rules (Part 7.3):
 * <ul>
 *   <li>Team Leader: create, edit, delete, assign and move any task,</li>
 *   <li>Member: only moves tasks assigned to THEMSELVES (403 otherwise),</li>
 *   <li>Faculty Advisor: read-only (403 on any mutation).</li>
 * </ul>
 * Assignees must be MEMBER or TEAM_LEADER of the project — never an advisor
 * or an outsider. Overdue is computed live (see {@link OverdueCalculator}).</p>
 */
@Service
public class TaskService {

    private static final Set<String> SORT_FIELDS = Set.of("due_date", "created_at");
    private static final Set<String> SORT_DIRECTIONS = Set.of("asc", "desc");

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final PermissionService permissionService;
    private final Clock clock;

    public TaskService(TaskRepository taskRepository,
                       ProjectRepository projectRepository,
                       ProjectMemberRepository memberRepository,
                       UserRepository userRepository,
                       PermissionService permissionService,
                       Clock clock) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.permissionService = permissionService;
        this.clock = clock;
    }

    @Transactional
    public TaskResponse create(Long projectId, Long userId, TaskCreateRequest request) {
        permissionService.requireLeader(projectId, userId);
        Project project = requireProject(projectId);
        validateDates(request.startDate(), request.dueDate());

        Task task = new Task();
        task.setProject(project);
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setAssignedTo(resolveAssignee(projectId, request.assigneeId()));
        task.setCreatedBy(requireUser(userId));
        task.setStartDate(request.startDate());
        task.setDueDate(request.dueDate());
        task.setPriority(request.priority() == null ? TaskPriority.MEDIUM : request.priority());
        taskRepository.save(task);

        return toResponse(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(Long projectId, Long userId,
                                   TaskStatus status, TaskPriority priority,
                                   Long assigneeId, String search, boolean overdueOnly,
                                   String sort, String direction) {
        permissionService.requireParticipant(projectId, userId);

        String trimmedSearch = (search == null || search.isBlank()) ? null : search.trim();
        List<Task> tasks = taskRepository.search(projectId, status, priority, assigneeId,
                trimmedSearch, overdueOnly);

        // In-memory sort with a server-side whitelist (no SQL injection surface,
        // and list sizes are small at course-project scale).
        tasks.sort(comparator(sort, direction));

        return tasks.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse get(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        permissionService.requireParticipant(task.getProject().getId(), userId);
        return toResponse(task);
    }

    @Transactional
    public TaskResponse update(Long taskId, Long userId, TaskUpdateRequest request) {
        Task task = requireTask(taskId);
        permissionService.requireLeader(task.getProject().getId(), userId);
        validateDates(request.startDate(), request.dueDate());

        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setAssignedTo(resolveAssignee(task.getProject().getId(), request.assigneeId()));
        task.setStartDate(request.startDate());
        task.setDueDate(request.dueDate());
        task.setPriority(request.priority());
        taskRepository.save(task);

        return toResponse(task);
    }

    /**
     * The Kanban move. A Team Leader may move any task of their project;
     * a Member only tasks assigned to themselves.
     */
    @Transactional
    public TaskResponse changeStatus(Long taskId, Long userId, TaskStatusUpdateRequest request) {
        Task task = requireTask(taskId);
        ProjectMember membership =
                permissionService.requireParticipant(task.getProject().getId(), userId);

        boolean isLeader = membership.getRole() == ProjectRole.TEAM_LEADER;
        boolean isOwnTask = task.getAssignedTo() != null
                && task.getAssignedTo().getId().equals(userId);

        if (!isLeader && !isOwnTask) {
            throw new ForbiddenException(
                    "Members can only change the status of tasks assigned to them");
        }

        task.setStatus(request.status());
        taskRepository.save(task);
        return toResponse(task);
    }

    @Transactional
    public void delete(Long taskId, Long userId) {
        Task task = requireTask(taskId);
        permissionService.requireLeader(task.getProject().getId(), userId);
        taskRepository.delete(task);
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private TaskResponse toResponse(Task task) {
        LocalDate today = LocalDate.now(clock);
        boolean overdue = OverdueCalculator.isOverdue(task.getDueDate(), task.getStatus(), today);
        long days = OverdueCalculator.daysOverdue(task.getDueDate(), today);
        return TaskMapper.toResponse(task, overdue, days);
    }

    /**
     * Assignee must be a MEMBER or TEAM_LEADER of the project —
     * never an advisor, never an outsider (Part 13, edge case 10).
     */
    private User resolveAssignee(Long projectId, Long assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new BadRequestException("Assigned user does not exist"));
        ProjectMember membership = memberRepository.findByProjectIdAndUserId(projectId, assigneeId)
                .orElseThrow(() -> new BadRequestException(
                        "Tasks can only be assigned to members of this project"));
        if (membership.getRole() == ProjectRole.FACULTY_ADVISOR) {
            throw new BadRequestException("Tasks cannot be assigned to a Faculty Advisor");
        }
        return assignee;
    }

    private Comparator<Task> comparator(String sort, String direction) {
        String sortField = sort == null ? "created_at" : sort;
        String dir = direction == null ? "asc" : direction;
        if (!SORT_FIELDS.contains(sortField)) {
            throw new BadRequestException("Sort field must be one of: due_date, created_at");
        }
        if (!SORT_DIRECTIONS.contains(dir)) {
            throw new BadRequestException("Sort direction must be asc or desc");
        }
        Comparator<Task> base = "due_date".equals(sortField)
                ? Comparator.comparing(Task::getDueDate,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                : Comparator.comparing(Task::getCreatedAt);
        return "desc".equals(dir) ? base.reversed() : base;
    }

    private void validateDates(LocalDate startDate, LocalDate dueDate) {
        if (dueDate.isBefore(startDate)) {
            throw new BadRequestException("Due date must be on or after the start date");
        }
    }

    private Task requireTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("Task not found"));
    }

    private Project requireProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
