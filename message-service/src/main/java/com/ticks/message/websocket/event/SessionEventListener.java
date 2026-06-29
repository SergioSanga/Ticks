package com.ticks.message.websocket.event;

import com.ticks.message.enums.UserStatus;
import com.ticks.message.websocket.security.StompPrincipal;
import com.ticks.message.websocket.service.UserStatusService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionEventListener {

    private static final Logger log = LoggerFactory.getLogger(SessionEventListener.class);

    private final ConcurrentHashMap<String, UUID> sessionUsers = new ConcurrentHashMap<>();
    private final UserStatusService userStatusService;

    public SessionEventListener(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
    }

    @EventListener
    public void onSessionConnect(SessionConnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();

        if (accessor.getUser() instanceof StompPrincipal principal) {
            UUID userId = UUID.fromString(principal.getName());
            sessionUsers.put(sessionId, userId);
            userStatusService.updateStatus(userId, UserStatus.ONLINE);
            log.debug("User {} connected (session: {})", userId, sessionId);
        }
    }

    @EventListener
    public void onSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();

        UUID userId = sessionUsers.remove(sessionId);
        if (userId != null) {
            boolean hasMoreSessions = sessionUsers.containsValue(userId);
            if (!hasMoreSessions) {
                userStatusService.removeUser(userId);
                log.debug("User {} disconnected (session: {})", userId, sessionId);
            }
        }
    }
}
