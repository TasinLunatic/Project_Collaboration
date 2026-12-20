package com.projectkanban.repository;

import com.projectkanban.entity.ProjectMember;
import com.projectkanban.entity.ProjectRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    Optional<ProjectMember> findByProjectIdAndUserId(Long projectId, Long userId);

    boolean existsByProjectIdAndUserId(Long projectId, Long userId);

    List<ProjectMember> findByProjectId(Long projectId);

    /** All memberships of one user (used to scope dashboard statistics). */
    List<ProjectMember> findByUserId(Long userId);

    long countByProjectIdAndRole(Long projectId, ProjectRole role);

    /**
     * "Is there another TEAM_LEADER besides this user?" — used to protect the
     * project from losing its only leader.
     */
    boolean existsByProjectIdAndRoleAndUserIdNot(Long projectId, ProjectRole role, Long userId);

    /** Project-creation rule: does the user belong to any project? */
    boolean existsByUserId(Long userId);

    /** Project-creation rule: does the user lead at least one project? */
    boolean existsByUserIdAndRole(Long userId, ProjectRole role);
}
