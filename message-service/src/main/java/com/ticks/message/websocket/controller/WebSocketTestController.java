package com.ticks.message.websocket.controller;

import com.ticks.message.websocket.dto.request.TestConnectionRequest;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.WebSocketTestService;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;

@Controller
public class WebSocketTestController {

    private static final String TEST_QUEUE_DESTINATION = "/queue/ws/test-user";

    private final WebSocketTestService webSocketTestService;
    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketTestController(WebSocketTestService webSocketTestService, SimpMessagingTemplate messagingTemplate) {
        this.webSocketTestService = webSocketTestService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/ws/test")
    public void testConnection(
            @Payload(required = false) TestConnectionRequest payload,
            Principal principal,
            @Header(name = SimpMessageHeaderAccessor.SESSION_ATTRIBUTES, required = false) Map<String, Object> sessionAttributes,
            @Header(SimpMessageHeaderAccessor.SESSION_ID_HEADER) String sessionId
    ) {
        RealtimeEvent<TestConnectionResponse> event = webSocketTestService.buildTestConnectionEvent(
                payload.clientId(),
                principal,
                sessionAttributes
        );
        messagingTemplate.convertAndSend(TEST_QUEUE_DESTINATION + sessionId, event);
    }
}
