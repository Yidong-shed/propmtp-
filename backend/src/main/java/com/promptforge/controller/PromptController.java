package com.promptforge.controller;

import com.promptforge.dto.request.CreatePromptRequest;
import com.promptforge.dto.request.UpdatePromptRequest;
import com.promptforge.dto.response.ApiResponse;
import com.promptforge.dto.response.PromptResponse;
import com.promptforge.dto.response.PromptVersionResponse;
import com.promptforge.security.UserPrincipal;
import com.promptforge.service.PromptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PromptController {

    private final PromptService promptService;

    @PostMapping("/projects/{projectId}/prompts")
    public ResponseEntity<ApiResponse<PromptResponse>> create(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreatePromptRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        PromptResponse result = promptService.create(projectId, request, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Prompt created with v1 snapshot", result));
    }

    @GetMapping("/projects/{projectId}/prompts")
    public ResponseEntity<ApiResponse<List<PromptResponse>>> listByProject(
            @PathVariable UUID projectId,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<PromptResponse> prompts = promptService.findByProject(projectId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(prompts));
    }

    @GetMapping("/prompts/{promptId}")
    public ResponseEntity<ApiResponse<PromptResponse>> get(
            @PathVariable UUID promptId,
            @AuthenticationPrincipal UserPrincipal principal) {
        PromptResponse result = promptService.findById(promptId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @PutMapping("/prompts/{promptId}")
    public ResponseEntity<ApiResponse<PromptResponse>> update(
            @PathVariable UUID promptId,
            @Valid @RequestBody UpdatePromptRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        PromptResponse result = promptService.update(promptId, request, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Prompt updated", result));
    }

    @GetMapping("/prompts/{promptId}/versions")
    public ResponseEntity<ApiResponse<List<PromptVersionResponse>>> getVersions(
            @PathVariable UUID promptId,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<PromptVersionResponse> versions = promptService.getVersions(promptId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(versions));
    }

    @PostMapping("/prompts/{promptId}/rollback/{versionId}")
    public ResponseEntity<ApiResponse<PromptResponse>> rollback(
            @PathVariable UUID promptId,
            @PathVariable UUID versionId,
            @AuthenticationPrincipal UserPrincipal principal) {
        PromptResponse result = promptService.rollback(promptId, versionId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("Rollback successful", result));
    }

    @GetMapping("/prompts/{promptId}/diff")
    public ResponseEntity<ApiResponse<Map<String, PromptVersionResponse>>> diff(
            @PathVariable UUID promptId,
            @RequestParam UUID a,
            @RequestParam UUID b,
            @AuthenticationPrincipal UserPrincipal principal) {
        Map<String, PromptVersionResponse> result = promptService.diff(promptId, a, b, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}
