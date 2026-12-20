package com.projectkanban.repository;

import com.projectkanban.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    /**
     * All projects the user participates in (any role), newest first.
     * One row per membership, but a user has at most one membership per
     * project thanks to the unique constraint.
     */
    @Query("select distinct p from Project p join p.memberships m where m.user.id = :userId order by p.createdAt desc")
    List<Project> findAllForUser(@Param("userId") Long userId);
}
