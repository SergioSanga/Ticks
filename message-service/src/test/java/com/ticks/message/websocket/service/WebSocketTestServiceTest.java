package com.ticks.message.websocket.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.message.websocket.auth.WebSocketAuthenticationInterceptor;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.enums.RealtimeEventType;
import com.ticks.message.websocket.event.RealtimeEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.Principal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class WebSocketTestServiceTest {

    private WebSocketTestService service;

    @BeforeEach
    void setUp() {
        service = new WebSocketTestService(new ObjectMapper());
    }

    @Test
    void buildTestConnectionEventReturnsConnectionEventForAuthenticatedUser() {
        Principal principal = () -> "user-123";

        RealtimeEvent<TestConnectionResponse> event = service.buildTestConnectionEvent(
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
    void buildTestConnectionEventFallsBackToSessionUserWhenPrincipalIsMissing() {
        RealtimeEvent<TestConnectionResponse> event = service.buildTestConnectionEvent(
                "{\"clientId\":\"client-abc\"}",
                null,
                Map.of(WebSocketAuthenticationInterceptor.USER_ID_SESSION_ATTRIBUTE, "user-from-session")
        );

        assertThat(event.payload().userId()).isEqualTo("user-from-session");
        assertThat(event.payload().clientId()).isEqualTo("client-abc");
    }
}
