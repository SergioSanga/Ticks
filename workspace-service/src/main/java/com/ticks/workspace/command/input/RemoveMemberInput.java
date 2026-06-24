package com.ticks.workspace.command.input;

import java.util.UUID;

public record RemoveMemberInput(UUID workspaceId, UUID targetUserId, UUID userId) {}
