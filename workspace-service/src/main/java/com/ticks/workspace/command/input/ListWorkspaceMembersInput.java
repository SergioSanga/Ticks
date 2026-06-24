package com.ticks.workspace.command.input;

import java.util.UUID;

public record ListWorkspaceMembersInput(UUID workspaceId, UUID userId) {}
