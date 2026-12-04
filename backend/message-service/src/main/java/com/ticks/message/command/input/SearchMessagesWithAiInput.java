package com.ticks.message.command.input;

import java.time.LocalDate;
import java.util.UUID;

public record SearchMessagesWithAiInput(
    UUID workspaceId,
    UUID userId,
    String query,
    UUID channelId,
    LocalDate from,
    LocalDate to,
    UUID authorId,
    int topK
) {}
