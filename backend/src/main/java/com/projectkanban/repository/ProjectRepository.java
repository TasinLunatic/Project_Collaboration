package com.projectkanban.repository;

import com.projectkanban.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    /**
     * All projects the user participates in (any role), newest first.
     * Navigates from the membership side — there is deliberately no reverse
     * collection on Project (deletion relies on the DB cascade).
     */
    @Query("select distinct m.project from ProjectMember m "
            + "where m.user.id = :userId order by m.project.createdAt desc")
    List<Project> findAllForUser(@Param("userId") Long userId);
}
