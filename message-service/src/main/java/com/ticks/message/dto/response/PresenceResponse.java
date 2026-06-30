package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;
import java.util.UUID;

public record PresenceResponse(
    @Schema(description = "Map of user ID to status (ONLINE, AWAY, OFFLINE)")
    Map<UUID, String> statuses
) {}
