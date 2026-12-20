package com.projectkanban.controller;

import com.projectkanban.dto.task.TaskCreateRequest;
import com.projectkanban.dto.task.TaskResponse;
import com.projectkanban.dto.task.TaskStatusUpdateRequest;
import com.projectkanban.dto.task.TaskUpdateRequest;
import com.projectkanban.entity.TaskPriority;
import com.projectkanban.entity.TaskStatus;
import com.projectkanban.service.TaskService;
import com.projectkanban.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Tasks", description = "Kanban task cards: create, list, update, status workflow, delete")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/projects/{projectId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a task card (Team Leader only)")
    public TaskResponse create(@PathVariable Long projectId,
                               @Valid @RequestBody TaskCreateRequest request) {
        return taskService.create(projectId, SecurityUtils.currentUserId(), request);
    }

    /**
     * Kanban board data with filters and sorting.
     * sort: due_date | created_at (default created_at) · dir: asc | desc (default asc)
     */
    @GetMapping("/projects/{projectId}/tasks")
    @Operation(summary = "List/filter/sort project tasks (participants only)")
    public List<TaskResponse> list(@PathVariable Long projectId,
                                   @RequestParam(required = false) TaskStatus status,
                                   @RequestParam(required = false) TaskPriority priority,
                                   @RequestParam(required = false) Long assigneeId,
                                   @RequestParam(required = false) String search,
                                   @RequestParam(defaultValue = "false") boolean overdueOnly,
                                   @RequestParam(defaultValue = "created_at") String sort,
                                   @RequestParam(defaultValue = "asc") String dir) {
        return taskService.list(projectId, SecurityUtils.currentUserId(),
                status, priority, assigneeId, search, overdueOnly, sort, dir);
    }

    @GetMapping("/tasks/{taskId}")
    @Operation(summary = "Task details (participants only; 404 for outsiders)")
    public TaskResponse get(@PathVariable Long taskId) {
        return taskService.get(taskId, SecurityUtils.currentUserId());
    }

    @PutMapping("/tasks/{taskId}")
    @Operation(summary = "Edit a task (Team Leader only)")
    public TaskResponse update(@PathVariable Long taskId,
                               @Valid @RequestBody TaskUpdateRequest request) {
        return taskService.update(taskId, SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/tasks/{taskId}/status")
    @Operation(summary = "Kanban move: Team Leader any task, Member only own tasks")
    public TaskResponse changeStatus(@PathVariable Long taskId,
                                     @Valid @RequestBody TaskStatusUpdateRequest request) {
        return taskService.changeStatus(taskId, SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a task (Team Leader only)")
    public void delete(@PathVariable Long taskId) {
        taskService.delete(taskId, SecurityUtils.currentUserId());
    }
}
