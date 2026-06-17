package com.ticks.message.websocket.controller;

import com.ticks.message.websocket.dto.request.TestConnectionRequest;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.WebSocketTestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebSocketTestControllerTest {

    @Mock
    private WebSocketTestService webSocketTestService;

    private WebSocketTestController controller;

    @BeforeEach
    void setUp() {
        controller = new WebSocketTestController(webSocketTestService);
    }

    @Test
    void testConnectionReturnsServiceResponseForCurrentUser() {
        TestConnectionRequest request = new TestConnectionRequest("client-abc");
        Principal principal = () -> "user-123";
        RealtimeEvent<TestConnectionResponse> serviceEvent = RealtimeEvent.now(
                RealtimeEventTypeEnum.CONNECTION_TESTED,
                null,
                null,
                new TestConnectionResponse("connected", "user-123", "client-abc")
        );

        when(webSocketTestService.buildTestConnectionEvent(
                request,
                principal
        )).thenReturn(serviceEvent);

        RealtimeEvent<TestConnectionResponse> event = controller.testConnection(
                request,
                principal
        );

        assertThat(event).isSameAs(serviceEvent);
    }
}
