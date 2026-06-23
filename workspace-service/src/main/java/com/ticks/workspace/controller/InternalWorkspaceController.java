package com.ticks.workspace.controller;

import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.enums.WorkspaceRole;
import com.ticks.workspace.exception.NotWorkspaceMemberException;
import com.ticks.workspace.exception.WorkspaceNotFoundException;
import com.ticks.workspace.repository.WorkspaceMemberRepository;
import com.ticks.workspace.repository.WorkspaceRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/internal")
public class InternalWorkspaceController {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;

    public InternalWorkspaceController(WorkspaceRepository workspaceRepository,
                                       WorkspaceMemberRepository workspaceMemberRepository) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
    }

    @GetMapping("/workspaces/{workspaceId}/members/{userId}/role")
    public ResponseEntity<WorkspaceMemberRoleResponseDto> getMemberRole(
            @PathVariable UUID workspaceId,
            @PathVariable UUID userId) {

        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException(
                        "Workspace not found with id: " + workspaceId));

        if (workspace.getCreatedBy().equals(userId)) {
            return ResponseEntity.ok(new WorkspaceMemberRoleResponseDto(WorkspaceRole.OWNER.name()));
        }

        return workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId)
                .map(member -> ResponseEntity.ok(new WorkspaceMemberRoleResponseDto(member.getRole().getName())))
                .orElseThrow(() -> new NotWorkspaceMemberException(
                        "User is not a member of workspace: " + workspaceId));
    }
}
