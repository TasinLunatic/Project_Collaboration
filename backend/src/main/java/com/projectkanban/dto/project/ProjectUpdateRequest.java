package com.projectkanban.dto.project;

import com.projectkanban.entity.ProjectStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Project edit payload (Team Leader only). Advisor changes go via the members API. */
public record ProjectUpdateRequest(
        @NotBlank(message = "Project name is required")
        @Size(max = 150, message = "Project name must be at most 150 characters")
        String name,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "Deadline is required")
        LocalDate deadline,

        @NotNull(message = "Project status is required")
        ProjectStatus status,

        @Size(max = 80, message = "Category must be at most 80 characters")
        String category) {
}
