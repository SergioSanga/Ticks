package com.ticks.message.websocket.dto;

public record TestConnectionResponse(
        String status,
        String userId,
        String clientId
) {
}
