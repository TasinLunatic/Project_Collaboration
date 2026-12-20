package com.projectkanban.repository;

import com.projectkanban.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByProjectId(Long projectId);

    /**
     * Filtered task search used by the Kanban board.
     * All filter parameters are optional (null = "no filter").
     * overdueOnly filters with the SAME rule the badge uses, evaluated by the
     * database against CURRENT_DATE — no stale flags, no stored columns.
     */
    @Query("""
            select t from Task t
            where t.project.id = :projectId
              and (:status is null or t.status = :status)
              and (:priority is null or t.priority = :priority)
              and (:assigneeId is null or t.assignedTo.id = :assigneeId)
              and (:search is null or lower(t.title) like lower(concat('%', :search, '%')))
              and (:overdueOnly = false or (t.dueDate < current_date and t.status <> com.projectkanban.entity.TaskStatus.COMPLETED))
            """)
    List<Task> search(@Param("projectId") Long projectId,
                      @Param("status") com.projectkanban.entity.TaskStatus status,
                      @Param("priority") com.projectkanban.entity.TaskPriority priority,
                      @Param("assigneeId") Long assigneeId,
                      @Param("search") String search,
                      @Param("overdueOnly") boolean overdueOnly);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, com.projectkanban.entity.TaskStatus status);

    @Query("""
            select count(t) from Task t
            where t.project.id = :projectId
              and t.status <> com.projectkanban.entity.TaskStatus.COMPLETED
              and t.dueDate < current_date
            """)
    long countOverdue(@Param("projectId") Long projectId);

    // --- dashboard aggregates (across several projects) ---
    List<Task> findByProjectIdIn(Collection<Long> projectIds);

    long countByProjectIdInAndStatus(Collection<Long> projectIds, com.projectkanban.entity.TaskStatus status);

    @Query("""
            select count(t) from Task t
            where t.project.id in :projectIds
              and t.status <> com.projectkanban.entity.TaskStatus.COMPLETED
              and t.dueDate < current_date
            """)
    long countOverdueIn(@Param("projectIds") Collection<Long> projectIds);
}
