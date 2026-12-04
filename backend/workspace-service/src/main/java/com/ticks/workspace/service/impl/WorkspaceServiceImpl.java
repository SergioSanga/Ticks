package com.ticks.workspace.service.impl;

import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceInviteResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.entity.RoleEntity;
import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.entity.WorkspaceMemberEntity;
import com.ticks.workspace.enums.WorkspaceRole;
import com.ticks.workspace.exception.ForbiddenException;
import com.ticks.workspace.exception.ConflictException;
import com.ticks.workspace.exception.NotFoundException;
import com.ticks.workspace.gateway.authservice.AuthServiceClient;
import com.ticks.workspace.mapper.WorkspaceMapper;
import com.ticks.workspace.repository.RoleRepository;
import com.ticks.workspace.repository.WorkspaceMemberRepository;
import com.ticks.workspace.repository.WorkspaceRepository;
import com.ticks.workspace.service.WorkspaceEventPublisher;
import com.ticks.workspace.service.WorkspaceService;
import com.ticks.workspace.service.DefaultChannelProvisioner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class WorkspaceServiceImpl implements WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMapper workspaceMapper;
    private final RoleRepository roleRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceEventPublisher workspaceEventPublisher;
    private final AuthServiceClient authServiceClient;
    private final DefaultChannelProvisioner defaultChannelProvisioner;

    public WorkspaceServiceImpl(WorkspaceRepository workspaceRepository,
                                WorkspaceMapper workspaceMapper,
                                RoleRepository roleRepository,
                                WorkspaceMemberRepository workspaceMemberRepository,
                                WorkspaceEventPublisher workspaceEventPublisher,
                                AuthServiceClient authServiceClient,
                                DefaultChannelProvisioner defaultChannelProvisioner) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMapper = workspaceMapper;
        this.roleRepository = roleRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.workspaceEventPublisher = workspaceEventPublisher;
        this.authServiceClient = authServiceClient;
        this.defaultChannelProvisioner = defaultChannelProvisioner;
    }

    @Transactional
    @Override
    public WorkspaceResponseDto create(WorkspaceRequestDto dto, UUID userId) {
        String slug = generateSlug(dto.name());

        if (workspaceRepository.existsBySlugAndCreatedBy(slug, userId)) {
            throw new ConflictException(
                    "error.workspace.already_exists",
                    dto.name()
            );
        }

        String inviteCode = generateUniqueInviteCode();
        WorkspaceEntity workspace = new WorkspaceEntity(dto.name(), slug, dto.icon(), inviteCode, userId);

        RoleEntity ownerRole = roleRepository.findByNameIgnoreCase(WorkspaceRole.OWNER.name())
                .orElseThrow(() -> new IllegalStateException("error.role.owner_not_seeded"));
        WorkspaceMemberEntity owner = new WorkspaceMemberEntity(workspace, userId, ownerRole);
        workspace.addMember(owner);

        WorkspaceEntity saved = workspaceRepository.save(workspace);
        defaultChannelProvisioner.request(saved.getId(), userId);
        int memberCount = (int) workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(saved.getId());
        WorkspaceResponseDto response = workspaceMapper.toResponse(saved, memberCount);
        workspaceEventPublisher.publishMemberJoined(response, userId, userId);
        return response;
    }

    @Transactional(readOnly = true)
    @Override
    public List<WorkspaceResponseDto> findAllByUser(UUID userId) {
        return workspaceRepository.findAllActiveByUser(userId)
                .stream()
                .map(w -> {
                    int count = (int) workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(w.getId());
                    return workspaceMapper.toResponse(w, count);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public WorkspaceResponseDto findById(UUID id, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new NotFoundException(
                        "error.workspace.not_found"
                ));

        getRoleInWorkspace(workspace, userId);

        int memberCount = (int) workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(workspace.getId());
        return workspaceMapper.toResponse(workspace, memberCount);
    }

    @Transactional
    @Override
    public WorkspaceResponseDto update(UUID id, WorkspaceUpdateRequestDto dto, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new NotFoundException(
                        "error.workspace.not_found"
                ));

        if (!workspace.getCreatedBy().equals(userId)) {
            throw new ForbiddenException(
                    "error.workspace.edit_forbidden"
            );
        }

        if (dto.name() != null && !dto.name().isBlank()) {
            String nuevoSlug = generateSlug(dto.name());
            if (!nuevoSlug.equals(workspace.getSlug()) &&
                    workspaceRepository.existsBySlugAndCreatedBy(nuevoSlug, userId)) {
                throw new ConflictException(
                        "error.workspace.already_exists",
                        dto.name()
                );
            }
            workspace.rename(dto.name());
            workspace.changeSlug(nuevoSlug);
        }

        if (dto.icon() != null) {
            workspace.changeIcon(dto.icon());
        }

        WorkspaceEntity saved = workspaceRepository.save(workspace);
        int memberCount = (int) workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(saved.getId());
        WorkspaceResponseDto response = workspaceMapper.toResponse(saved, memberCount);
        workspaceEventPublisher.publishMemberJoined(response, userId, userId);
        return response;
    }

    @Transactional
    @Override
    public void delete(UUID id, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new NotFoundException(
                        "error.workspace.not_found"
                ));

        if (!workspace.getCreatedBy().equals(userId)) {
            throw new ForbiddenException(
                    "error.workspace.delete_forbidden"
            );
        }

        workspace.delete();
        workspaceRepository.save(workspace);
    }

    private void requireMinimumRole(WorkspaceEntity workspace, UUID userId, WorkspaceRole minimum) {
        WorkspaceRole userRole = getRoleInWorkspace(workspace, userId);
        if (userRole.ordinal() > minimum.ordinal()) {
            throw new ForbiddenException("error.workspace.insufficient_role", minimum.name());
        }
    }

    private WorkspaceRole getRoleInWorkspace(WorkspaceEntity workspace, UUID userId) {
        if (workspace.getOwnerId().equals(userId)) {
            return WorkspaceRole.OWNER;
        }
        return workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspace.getId(), userId)
                .map(m -> WorkspaceRole.valueOf(m.getRole().getName()))
                .orElseThrow(() -> new ForbiddenException("error.workspace.access_denied"));
    }

    @Transactional(readOnly = true)
    @Override
    public WorkspaceMemberRoleResponseDto getMemberRole(UUID workspaceId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found", workspaceId));

        if (workspace.getOwnerId().equals(userId)) {
            return new WorkspaceMemberRoleResponseDto(WorkspaceRole.OWNER.name());
        }

        return workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId)
                .map(member -> new WorkspaceMemberRoleResponseDto(member.getRole().getName()))
                .orElseThrow(() -> new ForbiddenException("error.workspace.access_denied", workspaceId));
    }

    @Transactional(readOnly = true)
    @Override
    public List<UUID> getWorkspaceMemberIds(UUID workspaceId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found", workspaceId));

        return workspaceMemberRepository.findActiveMembersByWorkspaceId(workspaceId)
                .stream()
                .map(WorkspaceMemberEntity::getUserId)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public WorkspaceInviteResponseDto findByInviteCode(String code) {
        WorkspaceEntity workspace = workspaceRepository.findActiveByInviteCode(code)
                .orElseThrow(() -> new NotFoundException("error.workspace.invite_not_found"));

        int memberCount = (int) workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(workspace.getId());

        return new WorkspaceInviteResponseDto(
                workspace.getId(),
                workspace.getName(),
                workspace.getIcon(),
                memberCount
        );
    }

    @Transactional
    @Override
    public WorkspaceResponseDto joinWorkspace(String code, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveByInviteCode(code)
                .orElseThrow(() -> new NotFoundException("error.workspace.invite_not_found"));

        if (workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspace.getId(), userId).isPresent()) {
            throw new ConflictException("error.workspace.already_member");
        }

        Optional<WorkspaceMemberEntity> existingInactive = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspace.getId(), userId)
                .filter(m -> !m.getIsActive());

        if (existingInactive.isPresent()) {
            throw new ConflictException("error.workspace.member_was_removed");
        }

        RoleEntity memberRole = roleRepository.findByNameIgnoreCase(WorkspaceRole.MEMBER.name())
                .orElseThrow(() -> new IllegalStateException("error.role.member_not_seeded"));
        WorkspaceMemberEntity member = new WorkspaceMemberEntity(workspace, userId, memberRole);
        workspace.addMember(member);

        WorkspaceEntity saved = workspaceRepository.save(workspace);
        int memberCount = (int) workspaceMemberRepository.countByWorkspaceIdAndIsActiveTrue(saved.getId());
        WorkspaceResponseDto response = workspaceMapper.toResponse(saved, memberCount);
        workspaceEventPublisher.publishMemberJoined(response, userId, userId);
        return response;
    }

    @Transactional
    @Override
    public String regenerateInviteCode(UUID workspaceId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));

        requireMinimumRole(workspace, userId, WorkspaceRole.ADMIN);

        String newCode = generateUniqueInviteCode();
        workspace.changeInviteCode(newCode);
        workspaceRepository.save(workspace);

        return newCode;
    }

    @Transactional(readOnly = true)
    @Override
    public List<WorkspaceMemberResponseDto> findMembers(UUID workspaceId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));

        getRoleInWorkspace(workspace, userId);

        List<WorkspaceMemberEntity> members = workspaceMemberRepository
                .findActiveMembersByWorkspaceId(workspaceId);

        List<UUID> userIds = members.stream()
                .map(WorkspaceMemberEntity::getUserId)
                .toList();

        var userMap = authServiceClient.getUsersBatch(userIds);

        return members.stream()
                .map(m -> {
                    var user = userMap.get(m.getUserId());
                    return new WorkspaceMemberResponseDto(
                            m.getId(),
                            m.getUserId(),
                            user != null ? user.username() : null,
                            user != null ? user.name() : null,
                            m.getRole().getName(),
                            m.getCreatedAt(),
                            m.getIsActive()
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<WorkspaceMemberResponseDto> searchMembers(UUID workspaceId, UUID userId, String query, int limit) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));

        getRoleInWorkspace(workspace, userId);

        if (query == null || query.trim().length() < 3) {
            return List.of();
        }

        String normalized = query.trim().toLowerCase();
        int effectiveLimit = Math.min(Math.max(limit, 1), 10);

        List<WorkspaceMemberEntity> members = workspaceMemberRepository.findActiveMembersByWorkspaceId(workspaceId);

        List<UUID> userIds = members.stream().map(WorkspaceMemberEntity::getUserId).toList();
        var userMap = authServiceClient.getUsersBatch(userIds);

        return members.stream()
                .map(m -> {
                    var user = userMap.get(m.getUserId());
                    return new WorkspaceMemberResponseDto(
                            m.getId(),
                            m.getUserId(),
                            user != null ? user.username() : null,
                            user != null ? user.name() : null,
                            m.getRole().getName(),
                            m.getCreatedAt(),
                            m.getIsActive()
                    );
                })
                .filter(dto -> {
                    String username = dto.username() != null ? dto.username().toLowerCase() : "";
                    String name = dto.name() != null ? dto.name().toLowerCase() : "";
                    return username.contains(normalized) || name.contains(normalized);
                })
                .limit(effectiveLimit)
                .toList();
    }

    @Transactional
    @Override
    public void removeMember(UUID workspaceId, UUID targetUserId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));

        requireMinimumRole(workspace, userId, WorkspaceRole.ADMIN);

        if (workspace.getOwnerId().equals(targetUserId)) {
            throw new ConflictException("error.workspace.cannot_remove_owner");
        }

        WorkspaceMemberEntity member = workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, targetUserId)
                .orElseThrow(() -> new NotFoundException("error.workspace.member_not_found"));

        member.deactivate();
        workspaceMemberRepository.save(member);
    }

    @Transactional
    @Override
    public WorkspaceMemberRoleResponseDto updateMemberRole(UUID workspaceId, UUID targetUserId, String newRole, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));

        requireMinimumRole(workspace, userId, WorkspaceRole.ADMIN);

        if (workspace.getOwnerId().equals(targetUserId)) {
            throw new ConflictException("error.workspace.cannot_modify_owner");
        }

        WorkspaceMemberEntity member = workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, targetUserId)
                .orElseThrow(() -> new NotFoundException("error.workspace.member_not_found"));

        RoleEntity role = roleRepository.findByNameIgnoreCase(newRole)
                .orElseThrow(() -> new NotFoundException("error.role.not_found", newRole));

        member.assignRole(role);
        workspaceMemberRepository.save(member);

        return new WorkspaceMemberRoleResponseDto(role.getName());
    }

    @Transactional
    @Override
    public void reactivateMember(UUID workspaceId, UUID targetUserId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));

        requireMinimumRole(workspace, userId, WorkspaceRole.ADMIN);

        WorkspaceMemberEntity member = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId)
                .orElseThrow(() -> new NotFoundException("error.workspace.member_not_found"));

        if (member.getIsActive()) {
            throw new ConflictException("error.workspace.already_member");
        }

        RoleEntity memberRole = roleRepository.findByNameIgnoreCase(WorkspaceRole.MEMBER.name())
                .orElseThrow(() -> new IllegalStateException("error.role.member_not_seeded"));

        member.activate();
        member.assignRole(memberRole);
        workspace.addMember(member);
        workspaceMemberRepository.save(member);
        workspaceEventPublisher.publishMemberRemoved(workspaceId, targetUserId, userId);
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
