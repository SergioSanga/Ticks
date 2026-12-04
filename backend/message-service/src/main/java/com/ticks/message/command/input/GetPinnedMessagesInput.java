package com.ticks.message.command.input;

import java.util.UUID;
import org.springframework.data.domain.Pageable;

public record GetPinnedMessagesInput(UUID channelId, UUID userId, Pageable pageable) {}
