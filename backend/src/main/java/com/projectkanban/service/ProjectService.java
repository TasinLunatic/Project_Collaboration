package com.projectkanban.service;

import com.projectkanban.dto.member.MemberDto;
import com.projectkanban.dto.project.ProjectCreateRequest;
import com.projectkanban.dto.project.ProjectResponse;
import com.projectkanban.dto.project.ProjectSummaryDto;
import com.projectkanban.dto.project.ProjectUpdateRequest;
import com.projectkanban.entity.Project;
import com.projectkanban.entity.ProjectMember;
import com.projectkanban.entity.ProjectRole;
import com.projectkanban.entity.ProjectStatus;
import com.projectkanban.entity.User;
import com.projectkanban.exception.BadRequestException;
import com.projectkanban.exception.ForbiddenException;
import com.projectkanban.exception.NotFoundException;
import com.projectkanban.mapper.MemberMapper;
import com.projectkanban.mapper.ProjectMapper;
import com.projectkanban.mapper.UserMapper;
import com.projectkanban.repository.DocumentRepository;
import com.projectkanban.repository.ProjectMemberRepository;
import com.projectkanban.repository.ProjectRepository;
import com.projectkanban.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Project lifecycle: create / list / read / update / delete.
 *
 * <p>Authorization: reads require participation (404 otherwise), mutations
 * require the TEAM_LEADER role (403 for other participants).</p>
 *
 * <p>Creation rule (decision D11): a user may create a project when they
 * lead at least one project OR have no memberships anywhere yet — so pure
 * MEMBER / FACULTY_ADVISOR users cannot create projects (rubric test), while
 * brand-new users can still bootstrap their first project and become its
 * leader.</p>
 */
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final PermissionService permissionService;
    private final TaskStatisticsHelper statisticsHelper;
    private final FileStorageService fileStorageService;

    public ProjectService(ProjectRepository projectRepository,
                          ProjectMemberRepository memberRepository,
                          UserRepository userRepository,
                          DocumentRepository documentRepository,
                          PermissionService permissionService,
                          TaskStatisticsHelper statisticsHelper,
                          FileStorageService fileStorageService) {
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
        this.permissionService = permissionService;
        this.statisticsHelper = statisticsHelper;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public ProjectResponse create(Long userId, ProjectCreateRequest request) {
        if (permissionService.hasAnyMembership(userId)
                && !permissionService.leadsAnyProject(userId)) {
            throw new ForbiddenException(
                    "Only Team Leaders — or users who are not yet a member of any "
                            + "project — can create projects");
        }
        validateDates(request.startDate(), request.deadline());

        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        Project project = new Project();
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setDeadline(request.deadline());
        project.setStatus(request.status() == null ? ProjectStatus.ACTIVE : request.status());
        project.setCategory(request.category());
        project.setCreatedBy(creator);
        projectRepository.save(project);

        // The creator becomes the project's Team Leader.
        ProjectMember leader = new ProjectMember();
        leader.setProject(project);
        leader.setUser(creator);
        leader.setRole(ProjectRole.TEAM_LEADER);
        memberRepository.save(leader);

        // Optional advisor assignment at creation time.
        if (request.advisorUsernameOrEmail() != null
                && !request.advisorUsernameOrEmail().isBlank()) {
            String login = request.advisorUsernameOrEmail().trim();
            if (login.equalsIgnoreCase(creator.getUsername())
                    || login.equalsIgnoreCase(creator.getEmail())) {
                throw new BadRequestException("You cannot assign yourself as the faculty advisor");
            }
            User advisor = userRepository.findByUsernameOrEmailIgnoreCase(login)
                    .orElseThrow(() -> new NotFoundException("Advisor user not found"));
            ProjectMember advisorMembership = new ProjectMember();
            advisorMembership.setProject(project);
            advisorMembership.setUser(advisor);
            advisorMembership.setRole(ProjectRole.FACULTY_ADVISOR);
            memberRepository.save(advisorMembership);
        }

        return toResponse(project, userId);
    }

    @Transactional(readOnly = true)
    public List<ProjectSummaryDto> list(Long userId) {
        return projectRepository.findAllForUser(userId).stream()
                .map(project -> toSummary(project, userId))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(Long projectId, Long userId) {
        permissionService.requireParticipant(projectId, userId);
        Project project = requireProject(projectId);
        return toResponse(project, userId);
    }

    @Transactional
    public ProjectResponse update(Long projectId, Long userId, ProjectUpdateRequest request) {
        permissionService.requireLeader(projectId, userId);
        Project project = requireProject(projectId);

        validateDates(request.startDate(), request.deadline());

        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setDeadline(request.deadline());
        project.setStatus(request.status());
        project.setCategory(request.category());
        projectRepository.save(project);

        return toResponse(project, userId);
    }

    /**
     * Deletes the project. Database foreign keys CASCADE the memberships,
     * tasks, documents and feedback rows; the physical document files are
     * removed here first so nothing is orphaned.
     */
    @Transactional
    public void delete(Long projectId, Long userId) {
        permissionService.requireLeader(projectId, userId);
        Project project = requireProject(projectId);

        fileStorageService.deleteAllForProject(documentRepository.findByProjectId(projectId));
        projectRepository.delete(project);
    }

    // ------------------------------------------------------------------
    // DTO assembly
    // ------------------------------------------------------------------

    private ProjectSummaryDto toSummary(Project project, Long userId) {
        List<ProjectMember> members = memberRepository.findByProjectId(project.getId());
        ProjectRole myRole = members.stream()
                .filter(m -> m.getUser().getId().equals(userId))
                .map(ProjectMember::getRole)
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Project not found"));

        String leaderName = members.stream()
                .filter(m -> m.getRole() == ProjectRole.TEAM_LEADER)
                .map(m -> m.getUser().getFullName())
                .findFirst().orElse(null);
        List<String> advisorNames = members.stream()
                .filter(m -> m.getRole() == ProjectRole.FACULTY_ADVISOR)
                .map(m -> m.getUser().getFullName())
                .toList();

        return ProjectMapper.toSummary(project, myRole, leaderName, advisorNames,
                members.size(), statisticsHelper.compute(project.getId()));
    }

    private ProjectResponse toResponse(Project project, Long userId) {
        List<ProjectMember> members = memberRepository.findByProjectId(project.getId());
        ProjectRole myRole = members.stream()
                .filter(m -> m.getUser().getId().equals(userId))
                .map(ProjectMember::getRole)
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Project not found"));

        List<MemberDto> memberDtos = members.stream()
                .map(m -> MemberMapper.toDto(m, userId)).toList();
        MemberDto leader = members.stream()
                .filter(m -> m.getRole() == ProjectRole.TEAM_LEADER)
                .map(m -> MemberMapper.toDto(m, userId))
                .findFirst().orElse(null);
        List<MemberDto> advisors = members.stream()
                .filter(m -> m.getRole() == ProjectRole.FACULTY_ADVISOR)
                .map(m -> MemberMapper.toDto(m, userId))
                .toList();

        return ProjectMapper.toResponse(project, UserMapper.toSummary(project.getCreatedBy()),
                myRole, memberDtos, leader, advisors,
                statisticsHelper.compute(project.getId()));
    }

    private Project requireProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));
    }

    private void validateDates(java.time.LocalDate startDate, java.time.LocalDate deadline) {
        if (deadline.isBefore(startDate)) {
            throw new BadRequestException("Deadline must be on or after the start date");
        }
    }
}
