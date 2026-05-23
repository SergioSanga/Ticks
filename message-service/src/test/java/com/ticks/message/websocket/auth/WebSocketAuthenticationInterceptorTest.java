package com.ticks.message.websocket.auth;

import com.ticks.message.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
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

    private WebSocketAuthenticationInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new WebSocketAuthenticationInterceptor(tokenProvider);
    }

    @Test
    void preSendRejectsConnectWithoutBearerToken() {
        Message<byte[]> message = connectMessage(null);

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Valid bearer token");
    }

    @Test
    void preSendRejectsConnectWithInvalidBearerToken() {
        Message<byte[]> message = connectMessage("Bearer invalid-token");
        when(tokenProvider.validateToken("invalid-token")).thenReturn(false);

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(AccessDeniedException.class);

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
        assertThat(accessor.getSessionAttributes())
                .containsEntry(WebSocketAuthenticationInterceptor.USER_ID_SESSION_ATTRIBUTE, "user-123");
        verify(tokenProvider).validateToken("valid-token");
        verify(tokenProvider).getUserIdFromToken("valid-token");
    }

    @Test
    void preSendReattachesPrincipalFromSessionForSendFrames() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
        accessor.setSessionAttributes(new HashMap<>());
        accessor.getSessionAttributes().put("ws.userId", "user-123");

        Message<byte[]> authenticatedMessage = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        Message<?> result = interceptor.preSend(authenticatedMessage, null);

        StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
        assertThat(resultAccessor.getUser()).isNotNull();
        assertThat(resultAccessor.getUser().getName()).isEqualTo("user-123");
    }

    private Message<byte[]> connectMessage(String authorizationHeader) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setHeader("simpSessionAttributes", new HashMap<String, Object>());
        if (authorizationHeader != null) {
            accessor.setNativeHeader("Authorization", authorizationHeader);
        }

        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
