package com.ticks.message.websocket.security;

import com.ticks.message.security.JwtTokenProvider;
import com.ticks.message.util.function.MessageManager;
import com.ticks.message.websocket.exception.WebSocketAuthenticationException;
import com.ticks.message.websocket.exception.WebSocketBadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebSocketAuthenticationInterceptorTest {

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private MessageManager messageManager;

    private WebSocketAuthenticationInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new WebSocketAuthenticationInterceptor(tokenProvider, messageManager);
    }

    @Test
    void preSendRejectsConnectWithoutBearerToken() {
        when(messageManager.getMessage("error.websocket.auth.missingToken"))
                .thenReturn("Valid bearer token is required to connect to the message socket");
        Message<byte[]> message = connectMessage(null);

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(WebSocketAuthenticationException.class)
                .hasMessageContaining("Valid bearer token");
    }

    @Test
    void preSendRejectsConnectWithInvalidBearerToken() {
        when(messageManager.getMessage("error.websocket.auth.missingToken"))
                .thenReturn("Valid bearer token is required to connect to the message socket");
        Message<byte[]> message = connectMessage("Bearer invalid-token");
        when(tokenProvider.validateToken("invalid-token")).thenReturn(false);

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(WebSocketAuthenticationException.class);

        verify(tokenProvider).validateToken("invalid-token");
    }

    @Test
    void preSendAssignsPrincipalForValidConnectToken() {
        when(tokenProvider.validateToken("valid-token")).thenReturn(true);
        when(tokenProvider.getUserIdFromToken("valid-token")).thenReturn("user-123");

        Message<?> authenticatedMessage = interceptor.preSend(connectMessage("Bearer valid-token"), null);

        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(authenticatedMessage);
        assertThat(accessor.getUser()).isNotNull();
        assertThat(accessor.getUser().getName()).isEqualTo("user-123");
        verify(tokenProvider).validateToken("valid-token");
        verify(tokenProvider).getUserIdFromToken("valid-token");
    }

    @Test
    void preSendRejectsConnectWhenUserIdIsNull() {
        when(messageManager.getMessage("error.websocket.auth.invalidToken"))
                .thenReturn("Invalid token: missing subject claim");
        Message<byte[]> message = connectMessage("Bearer valid-token");
        when(tokenProvider.validateToken("valid-token")).thenReturn(true);
        when(tokenProvider.getUserIdFromToken("valid-token")).thenReturn(null);

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(WebSocketAuthenticationException.class)
                .hasMessageContaining("subject");

        verify(tokenProvider).validateToken("valid-token");
        verify(tokenProvider).getUserIdFromToken("valid-token");
    }

    @Test
    void preSendAllowsSubscribeToValidDestination() {
        Message<byte[]> message = subscribeMessage("/queue/errors");

        Message<?> result = interceptor.preSend(message, null);

        assertThat(result).isSameAs(message);
    }

    @Test
    void preSendRejectsSubscribeToInvalidDestination() {
        when(messageManager.getMessage("error.websocket.subscribe.invalidDestination", "unknowm"))
                .thenReturn("Invalid subscription destination: unknowm");
        Message<byte[]> message = subscribeMessage("unknowm");

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(WebSocketBadRequestException.class)
                .hasMessage("Invalid subscription destination: unknowm");
    }

    private Message<byte[]> connectMessage(String authorizationHeader) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        accessor.setHeader("simpSessionAttributes", new HashMap<String, Object>());
        if (authorizationHeader != null) {
            accessor.setNativeHeader("Authorization", authorizationHeader);
        }

        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Message<byte[]> subscribeMessage(String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setLeaveMutable(true);
        accessor.setDestination(destination);
        accessor.setNativeHeader("id", "sub-0");
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
