package com.ticks.message.websocket;

public record TestConnectionResponse(
        String status,
        String userId,
        String clientId
) {
}

