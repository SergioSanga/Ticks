package com.ticks.message.command.input;

import java.util.UUID;

public record GetChannelMessagesInput(UUID channelId, UUID userId) {
}
