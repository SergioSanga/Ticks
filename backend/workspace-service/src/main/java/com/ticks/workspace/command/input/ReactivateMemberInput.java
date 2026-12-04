package com.ticks.workspace.command.input;

import java.util.UUID;

public record ReactivateMemberInput(UUID workspaceId, UUID targetUserId, UUID userId) {}
