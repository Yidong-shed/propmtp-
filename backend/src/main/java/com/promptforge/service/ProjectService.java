package com.promptforge.service;

import com.promptforge.dto.request.AddMemberRequest;
import com.promptforge.dto.request.CreateProjectRequest;
import com.promptforge.dto.request.UpdateProjectRequest;
import com.promptforge.dto.response.ProjectResponse;
import com.promptforge.entity.Project;
import com.promptforge.entity.ProjectMember;
import com.promptforge.entity.User;
import com.promptforge.exception.BadRequestException;
import com.promptforge.exception.ForbiddenException;
import com.promptforge.exception.NotFoundException;
import com.promptforge.repository.ProjectMemberRepository;
import com.promptforge.repository.ProjectRepository;
import com.promptforge.repository.PromptRepository;
import com.promptforge.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final PromptRepository promptRepository;

    @Transactional
    public ProjectResponse create(CreateProjectRequest request, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        Project project = Project.builder()
                .name(request.getName())
                .description(request.getDescription())
                .owner(user)
                .build();
        project = projectRepository.save(project);

        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(user)
                .role(ProjectMember.Role.OWNER)
                .build();
        memberRepository.save(member);

        return toResponse(project);
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(UUID projectId, UUID userId) {
        Project project = findProject(projectId);
        checkAccess(projectId, userId);
        return toResponse(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findAllByUser(UUID userId) {
        return projectRepository.findAllByUserAccess(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProjectResponse update(UUID projectId, UpdateProjectRequest request, UUID userId) {
        Project project = findProject(projectId);
        checkOwner(project, userId);

        if (request.getName() != null) project.setName(request.getName());
        if (request.getDescription() != null) project.setDescription(request.getDescription());
        projectRepository.save(project);

        return toResponse(project);
    }

    @Transactional
    public void delete(UUID projectId, UUID userId) {
        Project project = findProject(projectId);
        checkOwner(project, userId);
        projectRepository.delete(project);
    }

    @Transactional
    public ProjectResponse addMember(UUID projectId, AddMemberRequest request, UUID userId) {
        Project project = findProject(projectId);
        checkOwner(project, userId);

        User targetUser = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new NotFoundException("User '" + request.getUsername() + "' not found"));

        if (memberRepository.existsByProjectIdAndUserId(projectId, targetUser.getId())) {
            throw new BadRequestException("User is already a member of this project");
        }

        ProjectMember.Role role;
        try {
            role = ProjectMember.Role.valueOf(request.getRole().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + request.getRole() + ". Must be EDITOR or VIEWER");
        }
        if (role == ProjectMember.Role.OWNER) {
            throw new BadRequestException("Cannot add a member with OWNER role");
        }

        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(targetUser)
                .role(role)
                .build();
        memberRepository.save(member);

        return toResponse(project);
    }

    @Transactional
    public ProjectResponse removeMember(UUID projectId, UUID memberUserId, UUID requesterId) {
        Project project = findProject(projectId);
        checkOwner(project, requesterId);

        if (project.getOwner().getId().equals(memberUserId)) {
            throw new BadRequestException("Cannot remove the project owner");
        }

        memberRepository.deleteByProjectIdAndUserId(projectId, memberUserId);
        return toResponse(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse.MemberInfo> getMembers(UUID projectId, UUID userId) {
        checkAccess(projectId, userId);
        return memberRepository.findAllByProjectId(projectId).stream()
                .map(m -> ProjectResponse.MemberInfo.builder()
                        .id(m.getUser().getId().toString())
                        .username(m.getUser().getUsername())
                        .email(m.getUser().getEmail())
                        .role(m.getRole().name())
                        .joinedAt(m.getJoinedAt())
                        .build())
                .toList();
    }

    private Project findProject(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));
    }

    private void checkAccess(UUID projectId, UUID userId) {
        boolean hasAccess = memberRepository.existsByProjectIdAndUserId(projectId, userId);
        if (!hasAccess) {
            throw new ForbiddenException("You do not have access to this project");
        }
    }

    private void checkOwner(Project project, UUID userId) {
        if (!project.getOwner().getId().equals(userId)) {
            throw new ForbiddenException("Only the project owner can perform this action");
        }
    }

    private ProjectResponse toResponse(Project project) {
        long promptCount = promptRepository.countByProjectId(project.getId());
        var members = memberRepository.findAllByProjectId(project.getId()).stream()
                .map(m -> ProjectResponse.MemberInfo.builder()
                        .id(m.getUser().getId().toString())
                        .username(m.getUser().getUsername())
                        .email(m.getUser().getEmail())
                        .role(m.getRole().name())
                        .joinedAt(m.getJoinedAt())
                        .build())
                .toList();

        return ProjectResponse.builder()
                .id(project.getId().toString())
                .name(project.getName())
                .description(project.getDescription())
                .owner(ProjectResponse.OwnerInfo.builder()
                        .id(project.getOwner().getId().toString())
                        .username(project.getOwner().getUsername())
                        .build())
                .members(members)
                .promptCount(promptCount)
                .createdAt(project.getCreatedAt())
                .updatedAt(project.getUpdatedAt())
                .build();
    }
}
