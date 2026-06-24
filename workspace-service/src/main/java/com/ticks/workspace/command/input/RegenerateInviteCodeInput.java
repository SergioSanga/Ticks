package com.ticks.workspace.command.input;

import java.util.UUID;

public record RegenerateInviteCodeInput(UUID workspaceId, UUID userId) {}
