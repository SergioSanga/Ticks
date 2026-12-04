package com.ticks.workspace.command.input;

import java.util.UUID;

public record DeleteWorkspaceInput(UUID id, UUID userId) {
}
