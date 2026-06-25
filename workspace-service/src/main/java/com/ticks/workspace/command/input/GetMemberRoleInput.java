package com.ticks.workspace.command.input;

import java.util.UUID;

public record GetMemberRoleInput(UUID workspaceId, UUID userId) {
}
