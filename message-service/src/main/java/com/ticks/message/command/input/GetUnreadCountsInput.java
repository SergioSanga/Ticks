package com.ticks.message.command.input;

import java.util.UUID;

public record GetUnreadCountsInput(
    UUID workspaceId,
    UUID userId
) {}
