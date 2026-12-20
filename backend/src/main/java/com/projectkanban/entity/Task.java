package com.projectkanban.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A Kanban card. Status follows the workflow TODO -> IN_PROGRESS -> COMPLETED.
 * "Overdue" is intentionally NOT a column: it is calculated on the fly as
 * (due_date < today AND status != COMPLETED) — see TaskService.
 */
@Entity
@Table(name = "tasks")
@Check(name = "chk_tasks_dates",
        constraints = "due_date IS NULL OR start_date IS NULL OR due_date >= start_date")
@Getter
@Setter
@NoArgsConstructor
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Deleting a project removes its tasks (matches schema.sql cascade).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_tasks_project"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Project project;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** May be null: the card exists but is not yet assigned to anyone. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to",
            foreignKey = @ForeignKey(name = "fk_tasks_assigned_to"))
    private User assignedTo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false,
            foreignKey = @ForeignKey(name = "fk_tasks_created_by"))
    private User createdBy;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20,
            columnDefinition = "ENUM('TODO','IN_PROGRESS','COMPLETED')")
    private TaskStatus status = TaskStatus.TODO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20,
            columnDefinition = "ENUM('LOW','MEDIUM','HIGH','URGENT')")
    private TaskPriority priority = TaskPriority.MEDIUM;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
