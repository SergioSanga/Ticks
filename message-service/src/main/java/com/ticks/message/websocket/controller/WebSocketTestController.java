package com.ticks.message.websocket.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.message.websocket.auth.WebSocketAuthenticationInterceptor;
import com.ticks.message.websocket.dto.TestConnectionResponse;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.event.RealtimeEventType;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.Map;

@Controller
public class WebSocketTestController {

    private static final String TEST_QUEUE_DESTINATION = "/queue/ws/test-user";

    private final ObjectMapper objectMapper;
    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketTestController(ObjectMapper objectMapper, SimpMessagingTemplate messagingTemplate) {
        this.objectMapper = objectMapper;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/ws/test")
    public void testConnection(
            @Payload(required = false) String payload,
            Principal principal,
            @Header(name = SimpMessageHeaderAccessor.SESSION_ATTRIBUTES, required = false) Map<String, Object> sessionAttributes,
            @Header(SimpMessageHeaderAccessor.SESSION_ID_HEADER) String sessionId
    ) {
        RealtimeEvent<TestConnectionResponse> event = buildTestConnectionEvent(payload, principal, sessionAttributes);
        messagingTemplate.convertAndSend(TEST_QUEUE_DESTINATION + sessionId, event);
    }

    RealtimeEvent<TestConnectionResponse> buildTestConnectionEvent(
            String payload,
            Principal principal,
            Map<String, Object> sessionAttributes
    ) {
        String userId = resolveUserId(principal, sessionAttributes);

        TestConnectionResponse response = new TestConnectionResponse(
                "connected",
                userId,
                extractClientId(payload)
        );

        return RealtimeEvent.now(RealtimeEventType.CONNECTION_TESTED, null, null, response);
    }

    private String resolveUserId(Principal principal, Map<String, Object> sessionAttributes) {
        if (principal != null && StringUtils.hasText(principal.getName())) {
            return principal.getName();
        }

        if (sessionAttributes != null) {
            Object userId = sessionAttributes.get(WebSocketAuthenticationInterceptor.USER_ID_SESSION_ATTRIBUTE);
            if (userId instanceof String userIdValue && StringUtils.hasText(userIdValue)) {
                return userIdValue;
            }
        }

        throw new AccessDeniedException("Socket principal is missing for this session");
    }

    private String extractClientId(String payload) {
        if (!StringUtils.hasText(payload)) {
            return null;
        }

        try {
            JsonNode clientId = objectMapper.readTree(payload).get("clientId");
            return clientId == null || clientId.isNull() ? null : clientId.asText();
        } catch (Exception ignored) {
            return null;
        }
    }
}
