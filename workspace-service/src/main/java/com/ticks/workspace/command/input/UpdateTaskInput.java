package com.ticks.workspace.command.input;

import com.ticks.workspace.dto.request.UpdateTaskRequestDto;
import java.util.UUID;

public record UpdateTaskInput(UUID workspaceId, UUID taskId, UUID userId, UpdateTaskRequestDto request) {
}
