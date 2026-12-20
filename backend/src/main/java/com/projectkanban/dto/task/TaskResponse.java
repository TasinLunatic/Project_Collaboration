package com.projectkanban.dto.task;

import com.projectkanban.dto.auth.UserSummaryDto;
import com.projectkanban.entity.TaskPriority;
import com.projectkanban.entity.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Full task card as returned by the API. overdue/daysOverdue are computed on
 * every response from the current date — they are never stored.
 */
public record TaskResponse(
        Long id,
        Long projectId,
        String title,
        String description,
        UserSummaryDto assignedTo,
        UserSummaryDto createdBy,
        LocalDate startDate,
        LocalDate dueDate,
        TaskStatus status,
        TaskPriority priority,
        boolean overdue,
        long daysOverdue,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
