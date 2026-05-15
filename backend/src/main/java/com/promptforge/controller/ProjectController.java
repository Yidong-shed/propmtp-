package com.promptforge.controller;

import com.promptforge.dto.request.AddMemberRequest;
import com.promptforge.dto.request.CreateProjectRequest;
import com.promptforge.dto.request.UpdateProjectRequest;
import com.promptforge.dto.response.ApiResponse;
import com.promptforge.dto.response.ProjectResponse;
import com.promptforge.security.UserPrincipal;
import com.promptforge.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    public ResponseEntity<ApiResponse<ProjectResponse>> create(
            @Valid @RequestBody CreateProjectRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProjectResponse result = projectService.create(request, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Project created", result));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProjectResponse>>> list(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<ProjectResponse> projects = projectService.findAllByUser(principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(projects));
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ApiResponse<ProjectResponse>> get(
            @PathVariable UUID projectId,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProjectResponse result = projectService.findById(projectId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @PutMapping("/{projectId}")
    public ResponseEntity<ApiResponse<ProjectResponse>> update(
            @PathVariable UUID projectId,
            @Valid @RequestBody UpdateProjectRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProjectResponse result = projectService.update(projectId, request, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Project updated", result));
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID projectId,
            @AuthenticationPrincipal UserPrincipal principal) {
        projectService.delete(projectId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Project deleted", null));
    }

    @PostMapping("/{projectId}/members")
    public ResponseEntity<ApiResponse<ProjectResponse>> addMember(
            @PathVariable UUID projectId,
            @Valid @RequestBody AddMemberRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProjectResponse result = projectService.addMember(projectId, request, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Member added", result));
    }

    @DeleteMapping("/{projectId}/members/{memberUserId}")
    public ResponseEntity<ApiResponse<ProjectResponse>> removeMember(
            @PathVariable UUID projectId,
            @PathVariable UUID memberUserId,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProjectResponse result = projectService.removeMember(projectId, memberUserId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Member removed", result));
    }

    @GetMapping("/{projectId}/members")
    public ResponseEntity<ApiResponse<List<ProjectResponse.MemberInfo>>> getMembers(
            @PathVariable UUID projectId,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<ProjectResponse.MemberInfo> members = projectService.getMembers(projectId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(members));
    }
}
