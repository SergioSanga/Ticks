package com.ticks.workspace.command.input;

import com.ticks.workspace.dto.request.WorkspaceRequestDto;

import java.util.UUID;

public record CreateWorkspaceInput(UUID userId, WorkspaceRequestDto request) {
}
