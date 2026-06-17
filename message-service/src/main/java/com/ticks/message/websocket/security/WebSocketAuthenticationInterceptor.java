package com.ticks.message.websocket.security;

import com.ticks.message.security.JwtTokenProvider;
import com.ticks.message.util.function.MessageManager;
import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.constants.SecurityConstants;
import com.ticks.message.websocket.exception.WebSocketAuthenticationException;
import com.ticks.message.websocket.exception.WebSocketBadRequestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketAuthenticationInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider tokenProvider;
    private final MessageManager messageManager;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor
                .getAccessor(message, StompHeaderAccessor.class);

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            return handleConnect(accessor, message);
        }

        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            handleSubscribe(accessor);
        }

        return message;
    }

    private Message<?> handleConnect(StompHeaderAccessor accessor, Message<?> message) {
        String token = extractBearerToken(accessor);
        if (!StringUtils.hasText(token) || !tokenProvider.validateToken(token)) {
            log.warn("Rejected websocket CONNECT attempt due to missing or invalid bearer token");
            throw new WebSocketAuthenticationException(
                    messageManager.getMessage("error.websocket.auth.missingToken"));
        }

        log.debug("Accepted websocket CONNECT attempt");
        String userId = tokenProvider.getUserIdFromToken(token);
        if (userId == null) {
            log.warn("Rejected websocket CONNECT due to missing subject in token");
            throw new WebSocketAuthenticationException(
                    messageManager.getMessage("error.websocket.auth.invalidToken"));
        }

        accessor.setUser(new StompPrincipal(userId));
        return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());
    }

    private void handleSubscribe(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null || (!destination.startsWith(ApiRoutes.TOPIC_DEST)
                && !destination.startsWith(ApiRoutes.QUEUE_DEST)
                && !destination.startsWith(ApiRoutes.USER_PREFIX))) {
            log.warn("Rejected SUBSCRIBE to invalid destination: {}", destination);
            throw new WebSocketBadRequestException(
                    messageManager.getMessage("error.websocket.subscribe.invalidDestination", destination));
        }
    }

    private String extractBearerToken(StompHeaderAccessor accessor) {
        String authorization = accessor.getFirstNativeHeader(SecurityConstants.AUTHORIZATION_HEADER);
        if (StringUtils.hasText(authorization) && authorization.startsWith(SecurityConstants.BEARER_PREFIX)) {
            return authorization.substring(SecurityConstants.BEARER_PREFIX.length());
        }
        return null;
    }
}
