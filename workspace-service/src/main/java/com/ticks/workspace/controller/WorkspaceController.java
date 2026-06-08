package com.ticks.workspace.controller;

import com.ticks.workspace.command.workspace.CreateWorkspaceCommand;
import com.ticks.workspace.command.workspace.DeleteWorkspaceCommand;
import com.ticks.workspace.command.workspace.FindAllWorkspacesCommand;
import com.ticks.workspace.command.workspace.FindWorkspaceByIdCommand;
import com.ticks.workspace.command.workspace.UpdateWorkspaceCommand;
import com.ticks.workspace.command.input.CreateWorkspaceInput;
import com.ticks.workspace.command.input.DeleteWorkspaceInput;
import com.ticks.workspace.command.input.FindWorkspaceByIdInput;
import com.ticks.workspace.command.input.UpdateWorkspaceInput;
import com.ticks.workspace.constants.ApiRoutes;
import com.ticks.workspace.constants.SecurityConstants;
import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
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
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.WORKSPACES)
public class WorkspaceController {

    private final CreateWorkspaceCommand createWorkspaceCommand;
    private final FindAllWorkspacesCommand findAllWorkspacesCommand;
    private final FindWorkspaceByIdCommand findWorkspaceByIdCommand;
    private final UpdateWorkspaceCommand updateWorkspaceCommand;
    private final DeleteWorkspaceCommand deleteWorkspaceCommand;

    public WorkspaceController(
            CreateWorkspaceCommand createWorkspaceCommand,
            FindAllWorkspacesCommand findAllWorkspacesCommand,
            FindWorkspaceByIdCommand findWorkspaceByIdCommand,
            UpdateWorkspaceCommand updateWorkspaceCommand,
            DeleteWorkspaceCommand deleteWorkspaceCommand) {
        this.createWorkspaceCommand = createWorkspaceCommand;
        this.findAllWorkspacesCommand = findAllWorkspacesCommand;
        this.findWorkspaceByIdCommand = findWorkspaceByIdCommand;
        this.updateWorkspaceCommand = updateWorkspaceCommand;
        this.deleteWorkspaceCommand = deleteWorkspaceCommand;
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
}
