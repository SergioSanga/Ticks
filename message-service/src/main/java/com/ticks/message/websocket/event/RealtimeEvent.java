package com.ticks.message.websocket.event;

import com.ticks.message.websocket.enums.RealtimeEventType;

import java.time.Instant;

public record RealtimeEvent<T>(
        RealtimeEventType type,
        String workspaceId,
        String channelId,
        T payload,
        Instant occurredAt
) {

    public static <T> RealtimeEvent<T> now(RealtimeEventType type, String workspaceId, String channelId, T payload) {
        return new RealtimeEvent<>(type, workspaceId, channelId, payload, Instant.now());
    }
}
