package com.promptforge.service;

import com.promptforge.dto.request.CreatePromptRequest;
import com.promptforge.dto.request.UpdatePromptRequest;
import com.promptforge.dto.response.PromptResponse;
import com.promptforge.dto.response.PromptVersionResponse;
import com.promptforge.entity.Prompt;
import com.promptforge.entity.PromptVersion;
import com.promptforge.entity.User;
import com.promptforge.exception.ForbiddenException;
import com.promptforge.exception.NotFoundException;
import com.promptforge.repository.ProjectMemberRepository;
import com.promptforge.repository.PromptRepository;
import com.promptforge.repository.PromptVersionRepository;
import com.promptforge.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PromptService {

    private final PromptRepository promptRepository;
    private final PromptVersionRepository versionRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;

    @Transactional
    public PromptResponse create(UUID projectId, CreatePromptRequest request, UUID userId) {
        checkEditAccess(projectId, userId);

        Prompt prompt = Prompt.builder()
                .project(memberRepository.findByProjectIdAndUserId(projectId, userId)
                        .orElseThrow().getProject())
                .name(request.getName())
                .description(request.getDescription())
                .category(request.getCategory())
                .tags(request.getTags())
                .variableSchema(request.getVariableSchema())
                .defaultModel(request.getDefaultModel())
                .environment(Prompt.Environment.DEV)
                .build();
        prompt = promptRepository.save(prompt);

        PromptVersion v1 = createVersion(prompt, 1, request.getContent(), "Initial version", userId);
        versionRepository.save(v1);

        prompt.setCurrentVersionId(v1.getId());
        promptRepository.save(prompt);

        return toResponse(prompt);
    }

    @Transactional(readOnly = true)
    public List<PromptResponse> findByProject(UUID projectId, UUID userId) {
        checkAccess(projectId, userId);
        return promptRepository.findAllByProjectIdOrderByUpdatedAtDesc(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PromptResponse findById(UUID promptId, UUID userId) {
        Prompt prompt = findPrompt(promptId);
        checkAccess(prompt.getProject().getId(), userId);
        return toResponse(prompt);
    }

    @Transactional
    public PromptResponse update(UUID promptId, UpdatePromptRequest request, UUID userId) {
        Prompt prompt = findPrompt(promptId);
        checkEditAccess(prompt.getProject().getId(), userId);

        if (request.getName() != null) prompt.setName(request.getName());
        if (request.getDescription() != null) prompt.setDescription(request.getDescription());
        if (request.getCategory() != null) prompt.setCategory(request.getCategory());
        if (request.getTags() != null) prompt.setTags(request.getTags());
        if (request.getVariableSchema() != null) prompt.setVariableSchema(request.getVariableSchema());
        if (request.getDefaultModel() != null) prompt.setDefaultModel(request.getDefaultModel());

        if (request.getContent() != null) {
            int nextVersion = versionRepository.findMaxVersionNumberByPromptId(promptId) + 1;
            String changelog = request.getChangelog() != null ? request.getChangelog() : "Updated to v" + nextVersion;
            PromptVersion newVersion = createVersion(prompt, nextVersion, request.getContent(), changelog, userId);
            versionRepository.save(newVersion);

            versionRepository.clearCurrentVersions(promptId);
            newVersion.setIsCurrent(true);
            versionRepository.save(newVersion);

            prompt.setCurrentVersionId(newVersion.getId());
        }

        promptRepository.save(prompt);
        return toResponse(prompt);
    }

    @Transactional(readOnly = true)
    public List<PromptVersionResponse> getVersions(UUID promptId, UUID userId) {
        Prompt prompt = findPrompt(promptId);
        checkAccess(prompt.getProject().getId(), userId);
        return versionRepository.findAllByPromptIdOrderByVersionNumberDesc(promptId).stream()
                .map(this::toVersionResponse)
                .toList();
    }

    @Transactional
    public PromptResponse rollback(UUID promptId, UUID versionId, UUID userId) {
        Prompt prompt = findPrompt(promptId);
        checkEditAccess(prompt.getProject().getId(), userId);

        PromptVersion target = versionRepository.findById(versionId)
                .orElseThrow(() -> new NotFoundException("Version not found"));

        if (!target.getPrompt().getId().equals(promptId)) {
            throw new NotFoundException("Version does not belong to this prompt");
        }

        versionRepository.clearCurrentVersions(promptId);
        target.setIsCurrent(true);
        versionRepository.save(target);

        prompt.setCurrentVersionId(target.getId());
        promptRepository.save(prompt);

        return toResponse(prompt);
    }

    @Transactional(readOnly = true)
    public Map<String, PromptVersionResponse> diff(UUID promptId, UUID versionAId, UUID versionBId, UUID userId) {
        Prompt prompt = findPrompt(promptId);
        checkAccess(prompt.getProject().getId(), userId);

        PromptVersion versionA = versionRepository.findById(versionAId)
                .orElseThrow(() -> new NotFoundException("Version A not found"));
        PromptVersion versionB = versionRepository.findById(versionBId)
                .orElseThrow(() -> new NotFoundException("Version B not found"));

        return Map.of(
                "versionA", toVersionResponse(versionA),
                "versionB", toVersionResponse(versionB)
        );
    }

    private Prompt findPrompt(UUID promptId) {
        return promptRepository.findById(promptId)
                .orElseThrow(() -> new NotFoundException("Prompt not found"));
    }

    private void checkAccess(UUID projectId, UUID userId) {
        if (!memberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new ForbiddenException("You do not have access to this project");
        }
    }

    private void checkEditAccess(UUID projectId, UUID userId) {
        var member = memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ForbiddenException("You do not have access to this project"));
        if (member.getRole() == com.promptforge.entity.ProjectMember.Role.VIEWER) {
            throw new ForbiddenException("Viewers cannot modify prompts. Upgrade to Editor or Owner role is required.");
        }
    }

    private PromptVersion createVersion(Prompt prompt, int versionNumber, String content, String changelog, UUID userId) {
        return PromptVersion.builder()
                .prompt(prompt)
                .versionNumber(versionNumber)
                .content(content)
                .changelog(changelog)
                .createdBy(userRepository.getReferenceById(userId))
                .isCurrent(false)
                .build();
    }

    private PromptResponse toResponse(Prompt prompt) {
        var currentVersion = prompt.getCurrentVersionId() != null
                ? versionRepository.findById(prompt.getCurrentVersionId()).orElse(null)
                : null;

        return PromptResponse.builder()
                .id(prompt.getId().toString())
                .projectId(prompt.getProject().getId().toString())
                .name(prompt.getName())
                .description(prompt.getDescription())
                .category(prompt.getCategory())
                .tags(prompt.getTags())
                .variableSchema(prompt.getVariableSchema())
                .content(currentVersion != null ? currentVersion.getContent() : null)
                .currentVersionNumber(currentVersion != null ? currentVersion.getVersionNumber() : null)
                .currentVersionId(prompt.getCurrentVersionId() != null ? prompt.getCurrentVersionId().toString() : null)
                .defaultModel(prompt.getDefaultModel())
                .environment(prompt.getEnvironment().name())
                .createdAt(prompt.getCreatedAt())
                .updatedAt(prompt.getUpdatedAt())
                .build();
    }

    private PromptVersionResponse toVersionResponse(PromptVersion version) {
        return PromptVersionResponse.builder()
                .id(version.getId().toString())
                .promptId(version.getPrompt().getId().toString())
                .versionNumber(version.getVersionNumber())
                .content(version.getContent())
                .changelog(version.getChangelog())
                .createdBy(version.getCreatedBy() != null ? version.getCreatedBy().getUsername() : null)
                .isCurrent(version.getIsCurrent())
                .createdAt(version.getCreatedAt())
                .build();
    }
}
