package com.projectkanban.controller;

import com.projectkanban.dto.project.ProjectCreateRequest;
import com.projectkanban.dto.project.ProjectResponse;
import com.projectkanban.dto.project.ProjectSummaryDto;
import com.projectkanban.dto.project.ProjectUpdateRequest;
import com.projectkanban.service.ProjectService;
import com.projectkanban.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Projects", description = "Project lifecycle: create, list, read, update, delete")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a project (the creator becomes its Team Leader)")
    public ProjectResponse create(@Valid @RequestBody ProjectCreateRequest request) {
        return projectService.create(SecurityUtils.currentUserId(), request);
    }

    @GetMapping
    @Operation(summary = "List the projects I participate in (any role)")
    public List<ProjectSummaryDto> list() {
        return projectService.list(SecurityUtils.currentUserId());
    }

    @GetMapping("/{projectId}")
    @Operation(summary = "Project details (participants only; 404 for outsiders)")
    public ProjectResponse get(@PathVariable Long projectId) {
        return projectService.get(projectId, SecurityUtils.currentUserId());
    }

    @PutMapping("/{projectId}")
    @Operation(summary = "Update a project (Team Leader only)")
    public ProjectResponse update(@PathVariable Long projectId,
                                  @Valid @RequestBody ProjectUpdateRequest request) {
        return projectService.update(projectId, SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a project incl. memberships, tasks, documents (Team Leader only)")
    public void delete(@PathVariable Long projectId) {
        projectService.delete(projectId, SecurityUtils.currentUserId());
    }
}
