package com.ticks.workspace.command.input;

import java.util.UUID;

public record DeleteTaskInput(UUID workspaceId, UUID taskId, UUID userId) {
}
