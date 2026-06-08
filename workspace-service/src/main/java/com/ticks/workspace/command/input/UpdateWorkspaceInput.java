package com.ticks.workspace.command.input;

import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;

import java.util.UUID;

public record UpdateWorkspaceInput(UUID id, UUID userId, WorkspaceUpdateRequestDto request) {
}
