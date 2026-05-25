package com.ticks.workspace.controller;

import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @PostMapping
    public ResponseEntity<WorkspaceResponseDto> create(
            @Valid @RequestBody WorkspaceRequestDto dto,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(workspaceService.create(dto, userId));
    }

    @GetMapping
    public ResponseEntity<List<WorkspaceResponseDto>> findAll(
            @RequestHeader("X-User-Id") UUID userId
    ) {
        return ResponseEntity.ok(workspaceService.findAllByUser(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkspaceResponseDto> findById(
            @PathVariable UUID id,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        return ResponseEntity.ok(workspaceService.findById(id, userId));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<WorkspaceResponseDto> update(
            @PathVariable UUID id,
            @Valid @RequestBody WorkspaceUpdateRequestDto dto,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        return ResponseEntity.ok(workspaceService.update(id, dto, userId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        workspaceService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }
}