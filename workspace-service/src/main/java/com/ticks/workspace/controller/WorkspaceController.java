package com.ticks.workspace.controller;

import com.ticks.workspace.command.input.CreateWorkspaceInput;
import com.ticks.workspace.command.input.DeleteWorkspaceInput;
import com.ticks.workspace.command.input.FindByInviteCodeInput;
import com.ticks.workspace.command.input.FindWorkspaceByIdInput;
import com.ticks.workspace.command.input.JoinWorkspaceInput;
import com.ticks.workspace.command.input.ListWorkspaceMembersInput;
import com.ticks.workspace.command.input.ReactivateMemberInput;
import com.ticks.workspace.command.input.RegenerateInviteCodeInput;
import com.ticks.workspace.command.input.RemoveMemberInput;
import com.ticks.workspace.command.input.UpdateMemberRoleInput;
import com.ticks.workspace.command.input.UpdateWorkspaceInput;
import com.ticks.workspace.command.workspace.CreateWorkspaceCommand;
import com.ticks.workspace.command.workspace.DeleteWorkspaceCommand;
import com.ticks.workspace.command.workspace.FindAllWorkspacesCommand;
import com.ticks.workspace.command.workspace.FindByInviteCodeCommand;
import com.ticks.workspace.command.workspace.FindWorkspaceByIdCommand;
import com.ticks.workspace.command.workspace.JoinWorkspaceCommand;
import com.ticks.workspace.command.workspace.ListWorkspaceMembersCommand;
import com.ticks.workspace.command.workspace.ReactivateMemberCommand;
import com.ticks.workspace.command.workspace.RegenerateInviteCodeCommand;
import com.ticks.workspace.command.workspace.RemoveMemberCommand;
import com.ticks.workspace.command.workspace.UpdateMemberRoleCommand;
import com.ticks.workspace.command.workspace.UpdateWorkspaceCommand;
import com.ticks.workspace.constants.ApiRoutes;
import com.ticks.workspace.constants.SecurityConstants;
import com.ticks.workspace.dto.request.UpdateMemberRoleRequestDto;
import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceInviteResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.WORKSPACES)
public class WorkspaceController {

    private final CreateWorkspaceCommand createWorkspaceCommand;
    private final FindAllWorkspacesCommand findAllWorkspacesCommand;
    private final FindWorkspaceByIdCommand findWorkspaceByIdCommand;
    private final UpdateWorkspaceCommand updateWorkspaceCommand;
    private final DeleteWorkspaceCommand deleteWorkspaceCommand;
    private final FindByInviteCodeCommand findByInviteCodeCommand;
    private final JoinWorkspaceCommand joinWorkspaceCommand;
    private final RegenerateInviteCodeCommand regenerateInviteCodeCommand;
    private final ListWorkspaceMembersCommand listWorkspaceMembersCommand;
    private final RemoveMemberCommand removeMemberCommand;
    private final UpdateMemberRoleCommand updateMemberRoleCommand;
    private final ReactivateMemberCommand reactivateMemberCommand;

    public WorkspaceController(
            CreateWorkspaceCommand createWorkspaceCommand,
            FindAllWorkspacesCommand findAllWorkspacesCommand,
            FindWorkspaceByIdCommand findWorkspaceByIdCommand,
            UpdateWorkspaceCommand updateWorkspaceCommand,
            DeleteWorkspaceCommand deleteWorkspaceCommand,
            FindByInviteCodeCommand findByInviteCodeCommand,
            JoinWorkspaceCommand joinWorkspaceCommand,
            RegenerateInviteCodeCommand regenerateInviteCodeCommand,
            ListWorkspaceMembersCommand listWorkspaceMembersCommand,
            RemoveMemberCommand removeMemberCommand,
            UpdateMemberRoleCommand updateMemberRoleCommand,
            ReactivateMemberCommand reactivateMemberCommand) {
        this.createWorkspaceCommand = createWorkspaceCommand;
        this.findAllWorkspacesCommand = findAllWorkspacesCommand;
        this.findWorkspaceByIdCommand = findWorkspaceByIdCommand;
        this.updateWorkspaceCommand = updateWorkspaceCommand;
        this.deleteWorkspaceCommand = deleteWorkspaceCommand;
        this.findByInviteCodeCommand = findByInviteCodeCommand;
        this.joinWorkspaceCommand = joinWorkspaceCommand;
        this.regenerateInviteCodeCommand = regenerateInviteCodeCommand;
        this.listWorkspaceMembersCommand = listWorkspaceMembersCommand;
        this.removeMemberCommand = removeMemberCommand;
        this.updateMemberRoleCommand = updateMemberRoleCommand;
        this.reactivateMemberCommand = reactivateMemberCommand;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WorkspaceResponseDto> create(
            @Valid @RequestBody WorkspaceRequestDto dto,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        WorkspaceResponseDto response = createWorkspaceCommand.execute(new CreateWorkspaceInput(userId, dto));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<WorkspaceResponseDto>> findAll(
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(findAllWorkspacesCommand.execute(userId));
    }

    @GetMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WorkspaceResponseDto> findById(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(findWorkspaceByIdCommand.execute(new FindWorkspaceByIdInput(id, userId)));
    }

    @PatchMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WorkspaceResponseDto> update(
            @PathVariable UUID id,
            @Valid @RequestBody WorkspaceUpdateRequestDto dto,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(updateWorkspaceCommand.execute(new UpdateWorkspaceInput(id, userId, dto)));
    }

    @DeleteMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        deleteWorkspaceCommand.execute(new DeleteWorkspaceInput(id, userId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping(ApiRoutes.WORKSPACE_INVITE)
    public ResponseEntity<WorkspaceInviteResponseDto> findByInviteCode(
            @PathVariable String code) {
        WorkspaceInviteResponseDto response = findByInviteCodeCommand.execute(new FindByInviteCodeInput(code));
        return ResponseEntity.ok(response);
    }

    @PostMapping(ApiRoutes.WORKSPACE_JOIN)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WorkspaceResponseDto> join(
            @PathVariable String code,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        WorkspaceResponseDto response = joinWorkspaceCommand.execute(new JoinWorkspaceInput(code, userId));
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PatchMapping(ApiRoutes.WORKSPACE_INVITE_CODE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> regenerateInviteCode(
            @PathVariable UUID workspaceId,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        String newCode = regenerateInviteCodeCommand.execute(new RegenerateInviteCodeInput(workspaceId, userId));
        return ResponseEntity.ok(Map.of("inviteCode", newCode));
    }

    @GetMapping(ApiRoutes.WORKSPACE_MEMBERS)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<WorkspaceMemberResponseDto>> listMembers(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(listWorkspaceMembersCommand.execute(new ListWorkspaceMembersInput(id, userId)));
    }

    @DeleteMapping(ApiRoutes.WORKSPACE_MEMBER_BY_ID)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID currentUserId) {
        removeMemberCommand.execute(new RemoveMemberInput(id, userId, currentUserId));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping(ApiRoutes.WORKSPACE_MEMBER_ROLE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WorkspaceMemberRoleResponseDto> updateMemberRole(
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateMemberRoleRequestDto request,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID currentUserId) {
        WorkspaceMemberRoleResponseDto response = updateMemberRoleCommand.execute(
                new UpdateMemberRoleInput(id, userId, request.role(), currentUserId));
        return ResponseEntity.ok(response);
    }

    @PostMapping(ApiRoutes.WORKSPACE_MEMBER_REACTIVATE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> reactivateMember(
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID currentUserId) {
        reactivateMemberCommand.execute(new ReactivateMemberInput(id, userId, currentUserId));
        return ResponseEntity.ok().build();
    }
}