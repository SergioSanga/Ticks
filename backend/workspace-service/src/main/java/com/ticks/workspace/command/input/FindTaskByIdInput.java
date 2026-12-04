package com.ticks.workspace.command.input;

import java.util.UUID;

public record FindTaskByIdInput(UUID workspaceId, UUID taskId, UUID userId) {
}
