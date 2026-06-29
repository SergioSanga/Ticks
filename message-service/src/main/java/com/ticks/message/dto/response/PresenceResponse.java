package com.ticks.message.dto.response;

import java.util.Map;
import java.util.UUID;

public record PresenceResponse(Map<UUID, String> statuses) {
}
