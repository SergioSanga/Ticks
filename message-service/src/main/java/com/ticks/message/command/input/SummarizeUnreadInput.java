package com.ticks.message.command.input;

import com.ticks.message.enums.SummaryMode;

import java.util.UUID;

public record SummarizeUnreadInput(
    UUID workspaceId,
    UUID userId,
    UUID conversationId,
    SummaryMode mode
) {

    public SummarizeUnreadInput(UUID workspaceId, UUID userId, UUID conversationId) {
        this(workspaceId, userId, conversationId, SummaryMode.BASIC);
    }
}
