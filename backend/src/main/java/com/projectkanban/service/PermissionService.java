package com.projectkanban.service;

import com.projectkanban.entity.ProjectMember;
import com.projectkanban.entity.ProjectRole;
import com.projectkanban.exception.ForbiddenException;
import com.projectkanban.exception.NotFoundException;
import com.projectkanban.repository.ProjectMemberRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Central project-membership authorization used by every service.
 *
 * <p>Status-code semantics per the course requirements:
 * <ul>
 *   <li>a user who does not participate in a project gets <b>404</b> (the
 *       resource is hidden — no information leaks about other teams),</li>
 *   <li>a participant whose role does not allow the action gets <b>403</b>.</li>
 * </ul>
 */
@Service
public class PermissionService {

    private final ProjectMemberRepository memberRepository;

    public PermissionService(ProjectMemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    /** The user's membership in the project, if any. */
    public Optional<ProjectMember> membership(Long projectId, Long userId) {
        return memberRepository.findByProjectIdAndUserId(projectId, userId);
    }

    /** 404 when the project does not exist OR the user does not participate. */
    public ProjectMember requireParticipant(Long projectId, Long userId) {
        return membership(projectId, userId)
                .orElseThrow(() -> new NotFoundException("Project not found"));
    }

    /** 404 for outsiders, 403 for participants who are not the Team Leader. */
    public ProjectMember requireLeader(Long projectId, Long userId) {
        ProjectMember membership = requireParticipant(projectId, userId);
        if (membership.getRole() != ProjectRole.TEAM_LEADER) {
            throw new ForbiddenException("Only the Team Leader can perform this action");
        }
        return membership;
    }

    /** 404 for outsiders, 403 for advisors (document uploads are leader/member only). */
    public ProjectMember requireLeaderOrMember(Long projectId, Long userId) {
        ProjectMember membership = requireParticipant(projectId, userId);
        if (membership.getRole() == ProjectRole.FACULTY_ADVISOR) {
            throw new ForbiddenException("Faculty Advisors cannot perform this action");
        }
        return membership;
    }

    /** 404 for outsiders, 403 for participants who are not the Faculty Advisor. */
    public ProjectMember requireAdvisor(Long projectId, Long userId) {
        ProjectMember membership = requireParticipant(projectId, userId);
        if (membership.getRole() != ProjectRole.FACULTY_ADVISOR) {
            throw new ForbiddenException("Only the Faculty Advisor can perform this action");
        }
        return membership;
    }

    /** Does the user lead at least one project? (project-creation rule) */
    public boolean leadsAnyProject(Long userId) {
        return memberRepository.existsByUserIdAndRole(userId, ProjectRole.TEAM_LEADER);
    }

    /** Does the user belong to any project in any role? (project-creation rule) */
    public boolean hasAnyMembership(Long userId) {
        return memberRepository.existsByUserId(userId);
    }
}
