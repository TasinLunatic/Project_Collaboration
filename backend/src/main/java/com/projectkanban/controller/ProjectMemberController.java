package com.projectkanban.controller;

import com.projectkanban.dto.member.MemberAddRequest;
import com.projectkanban.dto.member.MemberDto;
import com.projectkanban.dto.member.MemberUpdateRequest;
import com.projectkanban.service.ProjectMemberService;
import com.projectkanban.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/members")
@Tag(name = "Project Members", description = "Team and role management inside a project")
public class ProjectMemberController {

    private final ProjectMemberService memberService;

    public ProjectMemberController(ProjectMemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    @Operation(summary = "List project members (participants only)")
    public List<MemberDto> list(@PathVariable Long projectId) {
        return memberService.list(projectId, SecurityUtils.currentUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a registered user as MEMBER or FACULTY_ADVISOR (Team Leader only)")
    public MemberDto add(@PathVariable Long projectId,
                         @Valid @RequestBody MemberAddRequest request) {
        return memberService.add(projectId, SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/{membershipId}")
    @Operation(summary = "Change a membership's role — promoting a member is the leadership transfer (Team Leader only)")
    public MemberDto updateRole(@PathVariable Long projectId,
                                @PathVariable Long membershipId,
                                @Valid @RequestBody MemberUpdateRequest request) {
        return memberService.updateRole(projectId, membershipId, SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/{membershipId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a project member (Team Leader only; last leader protected)")
    public void remove(@PathVariable Long projectId, @PathVariable Long membershipId) {
        memberService.remove(projectId, membershipId, SecurityUtils.currentUserId());
    }
}
