package com.ticks.notification.command.input;

import java.util.UUID;

public record MarkAsReadInput(UUID id, UUID userId) {
}
