package com.ticks.message.command.input;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AnswerWithAiInput(
    UUID workspaceId,
    UUID userId,
    String question,
    List<UUID> messageIds,
    Map<UUID, String> authors
) {}
