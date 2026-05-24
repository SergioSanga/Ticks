package com.ticks.message.websocket.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.message.websocket.auth.WebSocketAuthenticationInterceptor;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.enums.RealtimeEventType;
import com.ticks.message.websocket.event.RealtimeEvent;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.Map;

@Service
public class WebSocketTestService {

    private final ObjectMapper objectMapper;

    public WebSocketTestService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public RealtimeEvent<TestConnectionResponse> buildTestConnectionEvent(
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
