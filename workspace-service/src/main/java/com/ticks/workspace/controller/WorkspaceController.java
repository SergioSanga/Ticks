package com.ticks.workspace.controller;

import com.ticks.workspace.command.workspace.*;
import com.ticks.workspace.constants.ApiRoutes;
import com.ticks.workspace.constants.SecurityConstants;
import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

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
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        createWorkspaceCommand.setInput(userId, dto);
        createWorkspaceCommand.execute();
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createWorkspaceCommand.getResponse());
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<WorkspaceResponseDto>> findAll(
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        findAllWorkspacesCommand.setInput(userId);
        findAllWorkspacesCommand.execute();
        return ResponseEntity.ok(findAllWorkspacesCommand.getResponse());
    }

    @GetMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WorkspaceResponseDto> findById(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        findWorkspaceByIdCommand.setInput(id, userId);
        findWorkspaceByIdCommand.execute();
        return ResponseEntity.ok(findWorkspaceByIdCommand.getResponse());
    }

    @PatchMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WorkspaceResponseDto> update(
            @PathVariable UUID id,
            @Valid @RequestBody WorkspaceUpdateRequestDto dto,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        updateWorkspaceCommand.setInput(id, userId, dto);
        updateWorkspaceCommand.execute();
        return ResponseEntity.ok(updateWorkspaceCommand.getResponse());
    }

    @DeleteMapping(ApiRoutes.WORKSPACE_BY_ID)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        deleteWorkspaceCommand.setInput(id, userId);
        deleteWorkspaceCommand.execute();
        return ResponseEntity.noContent().build();
    }
}