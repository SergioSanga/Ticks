package com.ticks.message.websocket.controller;

import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.dto.request.TestConnectionRequest;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.WebSocketTestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebSocketTestControllerTest {

    @Mock
    private WebSocketTestService webSocketTestService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Captor
    private ArgumentCaptor<RealtimeEvent<TestConnectionResponse>> eventCaptor;

    private WebSocketTestController controller;

    @BeforeEach
    void setUp() {
        controller = new WebSocketTestController(webSocketTestService, messagingTemplate);
    }

    @Test
    void testConnectionSendsResponseViaMessagingTemplate() {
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

        controller.testConnection(request, principal);

        verify(messagingTemplate).convertAndSendToUser(
                eq("user-123"),
                eq(WebSocketRoutes.WS_TEST_REPLY),
                eventCaptor.capture()
        );
        assertThat(eventCaptor.getValue()).isSameAs(serviceEvent);
    }
}
