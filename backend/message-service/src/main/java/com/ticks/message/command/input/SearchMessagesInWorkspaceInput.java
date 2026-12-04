package com.ticks.message.command.input;

import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public record SearchMessagesInWorkspaceInput(
    UUID workspaceId,
    UUID userId,
    String query,
    UUID channelId,
    LocalDate from,
    LocalDate to,
    UUID authorId,
    Pageable pageable
) {}