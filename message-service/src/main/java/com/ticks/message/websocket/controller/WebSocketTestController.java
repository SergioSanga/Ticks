package com.ticks.message.websocket.controller;

import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.dto.request.TestConnectionRequest;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.WebSocketTestService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class WebSocketTestController {

    private final WebSocketTestService webSocketTestService;
    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketTestController(WebSocketTestService webSocketTestService,
                                   SimpMessagingTemplate messagingTemplate) {
        this.webSocketTestService = webSocketTestService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping(ApiRoutes.WS_TEST)
    public void testConnection(
            @Payload(required = false) TestConnectionRequest request,
            Principal principal
    ) {
        RealtimeEvent<TestConnectionResponse> event = webSocketTestService
                .buildTestConnectionEvent(request, principal);
        messagingTemplate.convertAndSendToUser(
                principal.getName(),
                ApiRoutes.WS_TEST_REPLY,
                event
        );
    }
}
