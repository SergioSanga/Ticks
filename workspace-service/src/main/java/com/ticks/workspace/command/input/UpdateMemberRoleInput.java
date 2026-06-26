package com.ticks.workspace.command.input;

import java.util.UUID;

public record UpdateMemberRoleInput(UUID workspaceId, UUID targetUserId, String newRole, UUID userId) {}