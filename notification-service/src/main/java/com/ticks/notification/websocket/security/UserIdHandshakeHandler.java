package com.ticks.notification.websocket.security;

import com.ticks.notification.constants.SecurityConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class UserIdHandshakeHandler extends DefaultHandshakeHandler {

    @Override
    protected Principal determineUser(
            ServerHttpRequest request,
            WebSocketHandler webSocketHandler,
            Map<String, Object> attributes) {
        String userId = request.getHeaders().getFirst(SecurityConstants.USER_ID_HEADER);
        try {
            return new NotificationPrincipal(UUID.fromString(userId).toString());
        } catch (IllegalArgumentException | NullPointerException exception) {
            log.warn("WebSocket handshake did not contain a valid {} header", SecurityConstants.USER_ID_HEADER);
            return null;
        }
    }
}
