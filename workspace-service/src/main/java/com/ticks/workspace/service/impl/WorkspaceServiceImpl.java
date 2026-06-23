package com.ticks.workspace.service.impl;

import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.entity.RoleEntity;
import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.entity.WorkspaceMemberEntity;
import com.ticks.workspace.enums.WorkspaceRole;
import com.ticks.workspace.exception.AccessDeniedException;
import com.ticks.workspace.exception.ConflictException;
import com.ticks.workspace.exception.ResourceNotFoundException;
import com.ticks.workspace.mapper.WorkspaceMapper;
import com.ticks.workspace.repository.RoleRepository;
import com.ticks.workspace.repository.WorkspaceRepository;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.UUID;

@Service
public class WorkspaceServiceImpl implements WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMapper workspaceMapper;
    private final RoleRepository roleRepository;

    public WorkspaceServiceImpl(WorkspaceRepository workspaceRepository,
                                WorkspaceMapper workspaceMapper,
                                RoleRepository roleRepository) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMapper = workspaceMapper;
        this.roleRepository = roleRepository;
    }

    @Transactional
    @Override
    public WorkspaceResponseDto create(WorkspaceRequestDto dto, UUID userId) {
        String slug = generateSlug(dto.name());

        if (workspaceRepository.existsBySlugAndCreatedBy(slug, userId)) {
            throw new ConflictException(
                    "WORKSPACE_ALREADY_EXISTS",
                    "You already have a workspace with the name: " + dto.name()
            );
        }

        String inviteCode = generateUniqueInviteCode();
        WorkspaceEntity workspace = new WorkspaceEntity(dto.name(), slug, dto.icon(), inviteCode, userId);

        RoleEntity ownerRole = roleRepository.findByNameIgnoreCase(WorkspaceRole.OWNER.name())
                .orElseThrow(() -> new IllegalStateException("Owner role not seeded"));
        WorkspaceMemberEntity owner = new WorkspaceMemberEntity(workspace, userId, ownerRole);
        workspace.addMember(owner);

        return workspaceMapper.toResponse(workspaceRepository.save(workspace));
    }

    @Transactional(readOnly = true)
    @Override
    public List<WorkspaceResponseDto> findAllByUser(UUID userId) {
        return workspaceRepository.findAllActiveByUser(userId)
                .stream()
                .map(workspaceMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public WorkspaceResponseDto findById(UUID id, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "WORKSPACE_NOT_FOUND",
                        "Workspace not found"
                ));

        boolean isMember = workspace.getMembers().stream()
                .anyMatch(m -> m.getUserId().equals(userId) && m.getIsActive());

        if (!workspace.getCreatedBy().equals(userId) && !isMember) {
            throw new AccessDeniedException(
                    "WORKSPACE_ACCESS_DENIED",
                    "You do not have access to this workspace"
            );
        }

        return workspaceMapper.toResponse(workspace);
    }

    @Transactional
    @Override
    public WorkspaceResponseDto update(UUID id, WorkspaceUpdateRequestDto dto, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "WORKSPACE_NOT_FOUND",
                        "Workspace not found"
                ));

        if (!workspace.getCreatedBy().equals(userId)) {
            throw new AccessDeniedException(
                    "WORKSPACE_ACCESS_DENIED",
                    "Only the creator can edit this workspace"
            );
        }

        if (dto.name() != null && !dto.name().isBlank()) {
            String nuevoSlug = generateSlug(dto.name());
            if (!nuevoSlug.equals(workspace.getSlug()) &&
                    workspaceRepository.existsBySlugAndCreatedBy(nuevoSlug, userId)) {
                throw new ConflictException(
                        "WORKSPACE_ALREADY_EXISTS",
                        "You already have a workspace with the name: " + dto.name()
                );
            }
            workspace.rename(dto.name());
            workspace.changeSlug(nuevoSlug);
        }

        if (dto.icon() != null) {
            workspace.changeIcon(dto.icon());
        }

        return workspaceMapper.toResponse(workspaceRepository.save(workspace));
    }

    @Transactional
    @Override
    public void delete(UUID id, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "WORKSPACE_NOT_FOUND",
                        "Workspace not found"
                ));

        if (!workspace.getCreatedBy().equals(userId)) {
            throw new AccessDeniedException(
                    "WORKSPACE_ACCESS_DENIED",
                    "Only the creator can delete this workspace"
            );
        }

        workspace.delete();
        workspaceRepository.save(workspace);
    }

    private String generateSlug(String name) {
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD);
        return normalized
                .replaceAll("[\\p{InCombiningDiacriticalMarks}]", "")
                .toLowerCase()
                .trim()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-");
    }

    private String generateUniqueInviteCode() {
        String code;
        do {
            code = UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 8)
                    .toUpperCase();
        } while (workspaceRepository.existsByInviteCode(code));
        return code;
    }
}
