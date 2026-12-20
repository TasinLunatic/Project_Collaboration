package com.projectkanban.entity;

/**
 * The three mandatory Kanban statuses (Topic 4).
 * OVERDUE is deliberately NOT a fourth status — it is a computed flag.
 */
public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    COMPLETED
}
