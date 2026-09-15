package com.ticks.message.command.input;

import java.util.UUID;

public record SetMessagePinnedInput(UUID messageId, UUID userId, boolean pinned) {}
