package com.ticks.message.websocket.controller;

import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.enums.RealtimeEventType;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.WebSocketTestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.security.Principal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebSocketTestControllerTest {

    @Mock
    private WebSocketTestService webSocketTestService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    private WebSocketTestController controller;

    @BeforeEach
    void setUp() {
        controller = new WebSocketTestController(webSocketTestService, messagingTemplate);
    }

    @Test
    void testConnectionSendsServiceResponseToCurrentSessionQueue() {
        Principal principal = () -> "user-123";
        Map<String, Object> sessionAttributes = Map.of();
        RealtimeEvent<TestConnectionResponse> serviceEvent = RealtimeEvent.now(
                RealtimeEventType.CONNECTION_TESTED,
                null,
                null,
                new TestConnectionResponse("connected", "user-123", "client-abc")
        );

        when(webSocketTestService.buildTestConnectionEvent(
                "{\"clientId\":\"client-abc\"}",
                principal,
                sessionAttributes
        )).thenReturn(serviceEvent);

        controller.testConnection(
                "{\"clientId\":\"client-abc\"}",
                principal,
                sessionAttributes,
                "session-123"
        );

        ArgumentCaptor<RealtimeEvent<TestConnectionResponse>> eventCaptor = ArgumentCaptor.captor();
        verify(messagingTemplate).convertAndSend(
                org.mockito.ArgumentMatchers.eq("/queue/ws/test-usersession-123"),
                eventCaptor.capture()
        );

        assertThat(eventCaptor.getValue()).isSameAs(serviceEvent);
    }
}
