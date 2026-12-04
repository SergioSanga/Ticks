package com.ticks.workspace.command.input;

import java.util.UUID;

public record SearchWorkspaceMembersInput(UUID workspaceId, UUID userId, String query, int limit) {
}
