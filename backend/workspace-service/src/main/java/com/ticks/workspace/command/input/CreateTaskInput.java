package com.ticks.workspace.command.input;

import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import java.util.UUID;

public record CreateTaskInput(UUID workspaceId, UUID userId, CreateTaskRequestDto request) {
}
