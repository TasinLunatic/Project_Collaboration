package com.projectkanban.dto.task;

import com.projectkanban.entity.TaskStatus;
import jakarta.validation.constraints.NotNull;

/**
 * The Kanban move payload. A Team Leader may move any task of their project;
 * a Member only tasks assigned to themselves (enforced in the service).
 */
public record TaskStatusUpdateRequest(
        @NotNull(message = "Status is required")
        TaskStatus status) {
}
