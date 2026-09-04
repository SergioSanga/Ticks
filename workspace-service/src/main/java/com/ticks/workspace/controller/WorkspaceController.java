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
import com.ticks.workspace.command.input.SearchWorkspaceMembersInput;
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
import com.ticks.workspace.command.workspace.SearchWorkspaceMembersCommand;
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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Workspaces", description = "Workspace management endpoints")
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
    private final SearchWorkspaceMembersCommand searchWorkspaceMembersCommand;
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
            SearchWorkspaceMembersCommand searchWorkspaceMembersCommand,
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
        this.searchWorkspaceMembersCommand = searchWorkspaceMembersCommand;
        this.removeMemberCommand = removeMemberCommand;
        this.updateMemberRoleCommand = updateMemberRoleCommand;
        this.reactivateMemberCommand = reactivateMemberCommand;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a workspace", description = "Creates a new workspace for the authenticated user")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Workspace created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input")
    })
    public ResponseEntity<WorkspaceResponseDto> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Workspace creation data")
            @Valid @RequestBody WorkspaceRequestDto dto,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        WorkspaceResponseDto response = createWorkspaceCommand.execute(new CreateWorkspaceInput(userId, dto));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List workspaces", description = "Returns all workspaces for the authenticated user")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Workspaces retrieved successfully"))
    public ResponseEntity<List<WorkspaceResponseDto>> findAll(
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(findAllWorkspacesCommand.execute(userId));
    }

    @GetMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get workspace by ID", description = "Returns a workspace by its ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Workspace retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<WorkspaceResponseDto> findById(
            @Parameter(description = "Workspace ID") @PathVariable UUID id,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(findWorkspaceByIdCommand.execute(new FindWorkspaceByIdInput(id, userId)));
    }

    @PatchMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update workspace", description = "Updates an existing workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Workspace updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<WorkspaceResponseDto> update(
            @Parameter(description = "Workspace ID") @PathVariable UUID id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Workspace update data")
            @Valid @RequestBody WorkspaceUpdateRequestDto dto,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(updateWorkspaceCommand.execute(new UpdateWorkspaceInput(id, userId, dto)));
    }

    @DeleteMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Delete workspace", description = "Deletes a workspace by its ID")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Workspace deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Workspace ID") @PathVariable UUID id,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        deleteWorkspaceCommand.execute(new DeleteWorkspaceInput(id, userId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping(ApiRoutes.WORKSPACE_INVITE)
    @Operation(summary = "Find workspace by invite code", description = "Returns workspace details by invite code (public endpoint)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Workspace found"),
        @ApiResponse(responseCode = "404", description = "Invalid invite code")
    })
    public ResponseEntity<WorkspaceInviteResponseDto> findByInviteCode(
            @Parameter(description = "Invite code") @PathVariable String code) {
        WorkspaceInviteResponseDto response = findByInviteCodeCommand.execute(new FindByInviteCodeInput(code));
        return ResponseEntity.ok(response);
    }

    @PostMapping(ApiRoutes.WORKSPACE_JOIN)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Join workspace by invite code", description = "Joins a workspace using an invite code")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Joined workspace successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid invite code")
    })
    public ResponseEntity<WorkspaceResponseDto> join(
            @Parameter(description = "Invite code") @PathVariable String code,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        WorkspaceResponseDto response = joinWorkspaceCommand.execute(new JoinWorkspaceInput(code, userId));
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PatchMapping(ApiRoutes.WORKSPACE_INVITE_CODE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Regenerate invite code", description = "Regenerates the invite code for a workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Invite code regenerated"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<Map<String, String>> regenerateInviteCode(
            @Parameter(description = "Workspace ID") @PathVariable UUID workspaceId,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        String newCode = regenerateInviteCodeCommand.execute(new RegenerateInviteCodeInput(workspaceId, userId));
        return ResponseEntity.ok(Map.of("inviteCode", newCode));
    }

    @GetMapping(ApiRoutes.WORKSPACE_MEMBERS)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List workspace members", description = "Returns all members of a workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Members retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<List<WorkspaceMemberResponseDto>> listMembers(
            @Parameter(description = "Workspace ID") @PathVariable UUID id,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(listWorkspaceMembersCommand.execute(new ListWorkspaceMembersInput(id, userId)));
    }

    @GetMapping(ApiRoutes.WORKSPACE_MEMBERS_SEARCH)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Search workspace members", description = "Search members by username or name")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Members found"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<List<WorkspaceMemberResponseDto>> searchMembers(
            @Parameter(description = "Workspace ID") @PathVariable UUID id,
            @Parameter(description = "Search query") @org.springframework.web.bind.annotation.RequestParam String query,
            @Parameter(description = "Max results") @org.springframework.web.bind.annotation.RequestParam(defaultValue = "10") int limit,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(searchWorkspaceMembersCommand.execute(new SearchWorkspaceMembersInput(id, userId, query, limit)));
    }

    @DeleteMapping(ApiRoutes.WORKSPACE_MEMBER_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Remove workspace member", description = "Removes a member from a workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Member removed successfully"),
        @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Workspace or member not found")
    })
    public ResponseEntity<Void> removeMember(
            @Parameter(description = "Workspace ID") @PathVariable UUID id,
            @Parameter(description = "Member user ID") @PathVariable UUID userId,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID currentUserId) {
        removeMemberCommand.execute(new RemoveMemberInput(id, userId, currentUserId));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping(ApiRoutes.WORKSPACE_MEMBER_ROLE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update member role", description = "Updates the role of a workspace member")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Member role updated"),
        @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Workspace or member not found")
    })
    public ResponseEntity<WorkspaceMemberRoleResponseDto> updateMemberRole(
            @Parameter(description = "Workspace ID") @PathVariable UUID id,
            @Parameter(description = "Member user ID") @PathVariable UUID userId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Role update data")
            @Valid @RequestBody UpdateMemberRoleRequestDto request,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID currentUserId) {
        WorkspaceMemberRoleResponseDto response = updateMemberRoleCommand.execute(
                new UpdateMemberRoleInput(id, userId, request.role(), currentUserId));
        return ResponseEntity.ok(response);
    }

    @PostMapping(ApiRoutes.WORKSPACE_MEMBER_REACTIVATE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Reactivate workspace member", description = "Reactivates a deactivated workspace member")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Member reactivated"),
        @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Workspace or member not found")
    })
    public ResponseEntity<Void> reactivateMember(
            @Parameter(description = "Workspace ID") @PathVariable UUID id,
            @Parameter(description = "Member user ID") @PathVariable UUID userId,
            @Parameter(description = "Authenticated user ID") @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID currentUserId) {
        reactivateMemberCommand.execute(new ReactivateMemberInput(id, userId, currentUserId));
        return ResponseEntity.ok().build();
    }
}