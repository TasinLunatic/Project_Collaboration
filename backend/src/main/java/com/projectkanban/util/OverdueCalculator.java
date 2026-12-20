package com.projectkanban.util;

import com.projectkanban.entity.TaskStatus;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * The single source of truth for the OVERDUE rule (Topic 4 / Part 7.4):
 *
 * <pre>
 *   overdue = due_date &lt; today AND status != COMPLETED
 * </pre>
 *
 * It is a pure calculation — never stored in the database — so the flag
 * disappears automatically when the task is completed or the due date is
 * moved into the future. The same rule is also expressed in SQL inside
 * TaskRepository (countOverdue / search) for aggregate queries; both sides
 * are covered by the four-case test matrix.
 */
public final class OverdueCalculator {

    private OverdueCalculator() {
    }

    public static boolean isOverdue(LocalDate dueDate, TaskStatus status, LocalDate today) {
        return dueDate != null
                && status != TaskStatus.COMPLETED
                && dueDate.isBefore(today);
    }

    /** Whole days the task is overdue (0 when not overdue or due date missing). */
    public static long daysOverdue(LocalDate dueDate, LocalDate today) {
        if (dueDate == null) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(dueDate, today);
        return Math.max(days, 0);
    }
}
