package com.ticks.message.websocket.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.message.websocket.auth.WebSocketAuthenticationInterceptor;
import com.ticks.message.websocket.dto.TestConnectionResponse;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.event.RealtimeEventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Principal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class WebSocketTestControllerTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    private WebSocketTestController controller;

    @BeforeEach
    void setUp() {
        controller = new WebSocketTestController(new ObjectMapper(), messagingTemplate);
    }

    @Test
    void testConnectionSendsResponseToCurrentSessionQueue() {
        Principal principal = () -> "user-123";

        controller.testConnection(
                "{\"clientId\":\"client-abc\"}",
                principal,
                Map.of(),
                "session-123"
        );

        ArgumentCaptor<RealtimeEvent<TestConnectionResponse>> eventCaptor = ArgumentCaptor.captor();
        verify(messagingTemplate).convertAndSend(
                org.mockito.ArgumentMatchers.eq("/queue/ws/test-usersession-123"),
                eventCaptor.capture()
        );

        RealtimeEvent<TestConnectionResponse> event = eventCaptor.getValue();
        assertThat(event.type()).isEqualTo(RealtimeEventType.CONNECTION_TESTED);
        assertThat(event.payload().status()).isEqualTo("connected");
        assertThat(event.payload().userId()).isEqualTo("user-123");
        assertThat(event.payload().clientId()).isEqualTo("client-abc");
    }

    @Test
    void testConnectionReturnsConnectionEventForAuthenticatedUser() {
        Principal principal = () -> "user-123";

        RealtimeEvent<TestConnectionResponse> event = controller.buildTestConnectionEvent(
                "{\"clientId\":\"client-abc\"}",
                principal,
                Map.of()
        );

        assertThat(event.type()).isEqualTo(RealtimeEventType.CONNECTION_TESTED);
        assertThat(event.payload().status()).isEqualTo("connected");
        assertThat(event.payload().userId()).isEqualTo("user-123");
        assertThat(event.payload().clientId()).isEqualTo("client-abc");
        assertThat(event.occurredAt()).isNotNull();
    }

    @Test
    void testConnectionFallsBackToSessionUserWhenPrincipalIsMissing() {
        RealtimeEvent<TestConnectionResponse> event = controller.buildTestConnectionEvent(
                "{\"clientId\":\"client-abc\"}",
                null,
                Map.of(WebSocketAuthenticationInterceptor.USER_ID_SESSION_ATTRIBUTE, "user-from-session")
        );

        assertThat(event.payload().userId()).isEqualTo("user-from-session");
        assertThat(event.payload().clientId()).isEqualTo("client-abc");
    }
}
