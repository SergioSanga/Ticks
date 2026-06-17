package com.ticks.message.websocket.event;

import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;

import java.time.Instant;

public record RealtimeEvent<T>(
        RealtimeEventTypeEnum type,
        String workspaceId,
        String channelId,
        T payload,
        Instant occurredAt
) {

    public static <T> RealtimeEvent<T> now(RealtimeEventTypeEnum type, String workspaceId, String channelId, T payload) {
        return new RealtimeEvent<>(type, workspaceId, channelId, payload, Instant.now());
    }
}
