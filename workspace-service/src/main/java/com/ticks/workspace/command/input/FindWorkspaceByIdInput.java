package com.ticks.workspace.command.input;

import java.util.UUID;

public record FindWorkspaceByIdInput(UUID id, UUID userId) {
}
