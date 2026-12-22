package com.projectkanban.service;

import com.projectkanban.dto.member.MemberAddRequest;
import com.projectkanban.dto.member.MemberDto;
import com.projectkanban.dto.member.MemberUpdateRequest;
import com.projectkanban.entity.Project;
import com.projectkanban.entity.ProjectMember;
import com.projectkanban.entity.ProjectRole;
import com.projectkanban.entity.User;
import com.projectkanban.exception.BadRequestException;
import com.projectkanban.exception.ConflictException;
import com.projectkanban.exception.NotFoundException;
import com.projectkanban.mapper.MemberMapper;
import com.projectkanban.repository.ProjectMemberRepository;
import com.projectkanban.repository.ProjectRepository;
import com.projectkanban.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Team management: list / add / role-change / remove project members.
 * All mutations are Team Leader only; a project can never lose its last
 * Team Leader (leadership is transferred by promoting another member).
 */
@Service
public class ProjectMemberService {

    private final ProjectMemberRepository memberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final PermissionService permissionService;

    public ProjectMemberService(ProjectMemberRepository memberRepository,
                                ProjectRepository projectRepository,
                                UserRepository userRepository,
                                PermissionService permissionService) {
        this.memberRepository = memberRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.permissionService = permissionService;
    }

    @Transactional(readOnly = true)
    public List<MemberDto> list(Long projectId, Long userId) {
        permissionService.requireParticipant(projectId, userId);
        return memberRepository.findByProjectId(projectId).stream()
                .map(membership -> MemberMapper.toDto(membership, userId))
                .toList();
    }

    @Transactional
    public MemberDto add(Long projectId, Long userId, MemberAddRequest request) {
        permissionService.requireLeader(projectId, userId);

        if (request.role() != ProjectRole.MEMBER
                && request.role() != ProjectRole.FACULTY_ADVISOR) {
            throw new BadRequestException(
                    "You can only add members with role MEMBER or FACULTY_ADVISOR. "
                            + "Promote an existing member to Team Leader via the role-change endpoint.");
        }

        Project project = requireProject(projectId);
        User target = userRepository.findByUsernameOrEmailIgnoreCase(request.usernameOrEmail().trim())
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (memberRepository.existsByProjectIdAndUserId(projectId, target.getId())) {
            throw new ConflictException(
                    "User '" + target.getUsername() + "' is already a member of this project");
        }

        ProjectMember membership = new ProjectMember();
        membership.setProject(project);
        membership.setUser(target);
        membership.setRole(request.role());
        memberRepository.save(membership);

        return MemberMapper.toDto(membership, userId);
    }

    /**
     * Changes a membership's role. Promoting a member to TEAM_LEADER is the
     * leadership-transfer mechanism; demoting the last leader is rejected.
     */
    @Transactional
    public MemberDto updateRole(Long projectId, Long membershipId, Long userId,
                                MemberUpdateRequest request) {
        permissionService.requireLeader(projectId, userId);
        ProjectMember membership = findMembershipInProject(projectId, membershipId);

        if (membership.getRole() == ProjectRole.TEAM_LEADER
                && request.role() != ProjectRole.TEAM_LEADER
                && !hasAnotherLeader(projectId, membership.getUser().getId())) {
            throw new ConflictException(
                    "A project must keep at least one Team Leader. "
                            + "Promote another member to Team Leader first.");
        }

        membership.setRole(request.role());
        memberRepository.save(membership);
        return MemberMapper.toDto(membership, userId);
    }

    @Transactional
    public void remove(Long projectId, Long membershipId, Long userId) {
        permissionService.requireLeader(projectId, userId);
        ProjectMember membership = findMembershipInProject(projectId, membershipId);

        if (membership.getRole() == ProjectRole.TEAM_LEADER
                && !hasAnotherLeader(projectId, membership.getUser().getId())) {
            throw new ConflictException(
                    "Cannot remove the last Team Leader of the project. "
                            + "Promote another member to Team Leader first.");
        }

        memberRepository.delete(membership);
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private ProjectMember findMembershipInProject(Long projectId, Long membershipId) {
        return memberRepository.findById(membershipId)
                .filter(m -> m.getProject().getId().equals(projectId))
                .orElseThrow(() -> new NotFoundException("Membership not found"));
    }

    private boolean hasAnotherLeader(Long projectId, Long currentLeaderUserId) {
        return memberRepository.existsByProjectIdAndRoleAndUserIdNot(
                projectId, ProjectRole.TEAM_LEADER, currentLeaderUserId);
    }

    private Project requireProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));
    }
}
