package com.ticks.workspace.service;

import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceInviteResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;

import java.util.List;
import java.util.UUID;

public interface WorkspaceService {

    WorkspaceResponseDto create(WorkspaceRequestDto dto, UUID userId);
    List<WorkspaceResponseDto> findAllByUser(UUID userId);
    WorkspaceResponseDto findById(UUID id, UUID userId);
    WorkspaceResponseDto update(UUID id, WorkspaceUpdateRequestDto dto, UUID userId);
    void delete(UUID id, UUID userId);

    WorkspaceInviteResponseDto findByInviteCode(String code);
    WorkspaceResponseDto joinWorkspace(String code, UUID userId);
    String regenerateInviteCode(UUID workspaceId, UUID userId);

    List<WorkspaceMemberResponseDto> findMembers(UUID workspaceId, UUID userId);
    List<WorkspaceMemberResponseDto> searchMembers(UUID workspaceId, UUID userId, String query, int limit);
    void removeMember(UUID workspaceId, UUID targetUserId, UUID userId);

    WorkspaceMemberRoleResponseDto getMemberRole(UUID workspaceId, UUID userId);
    WorkspaceMemberRoleResponseDto updateMemberRole(UUID workspaceId, UUID targetUserId, String newRole, UUID userId);

    List<UUID> getWorkspaceMemberIds(UUID workspaceId);

    void reactivateMember(UUID workspaceId, UUID targetUserId, UUID userId);
}