package com.ticks.message.command.input;

import org.springframework.data.domain.Pageable;

import java.util.UUID;

public record SearchMessagesInput(UUID channelId, UUID userId, String query, Pageable pageable) {}
