package com.ticks.message.websocket.service;

import com.ticks.message.websocket.dto.request.TestConnectionRequest;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;

class WebSocketTestServiceTest {

    private WebSocketTestService service;

    @BeforeEach
    void setUp() {
        service = new WebSocketTestService();
    }

    @Test
    void buildTestConnectionEventReturnsConnectionEventForAuthenticatedUser() {
        Principal principal = () -> "user-123";
        TestConnectionRequest request = new TestConnectionRequest("client-abc");
        RealtimeEvent<TestConnectionResponse> event = service.buildTestConnectionEvent(
                request,
                principal
        );

        assertThat(event.type()).isEqualTo(RealtimeEventTypeEnum.CONNECTION_TESTED);
        assertThat(event.payload().status()).isEqualTo("connected");
        assertThat(event.payload().userId()).isEqualTo("user-123");
        assertThat(event.payload().clientId()).isEqualTo("client-abc");
        assertThat(event.occurredAt()).isNotNull();
    }
}
