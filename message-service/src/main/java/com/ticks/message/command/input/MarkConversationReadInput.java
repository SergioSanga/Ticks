package com.ticks.message.command.input;

import java.util.UUID;

public record MarkConversationReadInput(
    UUID workspaceId,
    UUID userId,
    UUID conversationId
) {}
