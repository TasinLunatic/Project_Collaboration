package com.projectkanban.mapper;

import com.projectkanban.dto.auth.UserSummaryDto;
import com.projectkanban.dto.task.TaskResponse;
import com.projectkanban.entity.Task;

/** Task entity -> API DTO (overdue flag computed by the caller). */
public final class TaskMapper {

    private TaskMapper() {
    }

    public static TaskResponse toResponse(Task task, boolean overdue, long daysOverdue) {
        UserSummaryDto assignee = task.getAssignedTo() == null
                ? null
                : UserMapper.toSummary(task.getAssignedTo());
        return new TaskResponse(
                task.getId(),
                task.getProject().getId(),
                task.getTitle(),
                task.getDescription(),
                assignee,
                UserMapper.toSummary(task.getCreatedBy()),
                task.getStartDate(),
                task.getDueDate(),
                task.getStatus(),
                task.getPriority(),
                overdue,
                daysOverdue,
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}
