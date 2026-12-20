package com.projectkanban.service;

import com.projectkanban.dto.project.TaskStatsDto;
import com.projectkanban.entity.TaskStatus;
import com.projectkanban.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Computes task statistics from live data (never stored, never hardcoded).
 * Also shared by the analytics module (Stage 6).
 */
@Service
public class TaskStatisticsHelper {

    private final TaskRepository taskRepository;

    public TaskStatisticsHelper(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional(readOnly = true)
    public TaskStatsDto compute(Long projectId) {
        long total = taskRepository.countByProjectId(projectId);
        long todo = taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.TODO);
        long inProgress = taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.IN_PROGRESS);
        long completed = taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.COMPLETED);
        long overdue = taskRepository.countOverdue(projectId);

        // completionRate = completed / total * 100, rounded to 1 decimal.
        // Zero tasks -> 0.0 (no division by zero).
        double rate = total == 0 ? 0.0 : Math.round(completed * 1000.0 / total) / 10.0;

        return new TaskStatsDto(total, todo, inProgress, completed, overdue, rate);
    }
}
