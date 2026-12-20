package com.projectkanban.dto.task;

import com.projectkanban.entity.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Team Leader edit payload (status changes go through the dedicated PATCH endpoint). */
public record TaskUpdateRequest(
        @NotBlank(message = "Task title is required")
        @Size(max = 200, message = "Task title must be at most 200 characters")
        String title,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        /** Optional: null unassigns the card. */
        Long assigneeId,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "Due date is required")
        LocalDate dueDate,

        @NotNull(message = "Priority is required")
        TaskPriority priority) {
}
