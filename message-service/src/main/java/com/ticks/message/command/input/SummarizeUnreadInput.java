package com.ticks.message.command.input;

import java.util.UUID;

public record SummarizeUnreadInput(
    UUID workspaceId,
    UUID userId,
    UUID conversationId
) {}
