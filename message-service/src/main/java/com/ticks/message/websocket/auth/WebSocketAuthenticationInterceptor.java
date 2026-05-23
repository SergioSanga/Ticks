package com.ticks.message.websocket.auth;

import com.ticks.message.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class WebSocketAuthenticationInterceptor implements ChannelInterceptor {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    public static final String USER_ID_SESSION_ATTRIBUTE = "ws.userId";

    private final JwtTokenProvider tokenProvider;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = extractBearerToken(accessor);
            if (!StringUtils.hasText(token) || !tokenProvider.validateToken(token)) {
                throw new AccessDeniedException("Valid bearer token is required to connect to the message socket");
            }
            String userId = tokenProvider.getUserIdFromToken(token);

            accessor.setUser(new StompPrincipal(userId));
            sessionAttributes(accessor).put(USER_ID_SESSION_ATTRIBUTE, userId);
            return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());
        }

        if (attachPrincipalFromSession(accessor)) {
            return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());
        }

        return message;
    }

    private boolean attachPrincipalFromSession(StompHeaderAccessor accessor) {
        if (accessor.getUser() != null) {
            return false;
        }

        Map<String, Object> sessionAttributes = sessionAttributes(accessor);

        Object userId = sessionAttributes.get(USER_ID_SESSION_ATTRIBUTE);
        if (userId instanceof String userIdValue && StringUtils.hasText(userIdValue)) {
            Principal principal = new StompPrincipal(userIdValue);
            accessor.setUser(principal);
            return true;
        }

        return false;
    }

    private Map<String, Object> sessionAttributes(StompHeaderAccessor accessor) {
        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes == null) {
            sessionAttributes = new HashMap<>();
            accessor.setHeader(SimpMessageHeaderAccessor.SESSION_ATTRIBUTES, sessionAttributes);
        }
        return sessionAttributes;
    }

    private String extractBearerToken(StompHeaderAccessor accessor) {
        String authorization = accessor.getFirstNativeHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(authorization) && authorization.startsWith(BEARER_PREFIX)) {
            return authorization.substring(BEARER_PREFIX.length());
        }
        return null;
    }
}
