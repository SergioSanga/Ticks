package com.ticks.message.websocket.dto.response;

public record TestConnectionResponse(
        String status,
        String userId,
        String clientId
) {
}
