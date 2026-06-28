package com.ticks.message.websocket.dto.request;

import java.util.Set;

public record StatusRequest(String status) {

    private static final Set<String> VALID_STATUSES = Set.of("ONLINE", "AWAY", "OFFLINE");

    public boolean isValid() {
        return status != null && VALID_STATUSES.contains(status);
    }
}
