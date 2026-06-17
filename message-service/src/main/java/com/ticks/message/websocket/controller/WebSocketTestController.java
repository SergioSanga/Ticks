package com.ticks.message.websocket.controller;

import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.dto.request.TestConnectionRequest;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.WebSocketTestService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class WebSocketTestController {

    private final WebSocketTestService webSocketTestService;

    public WebSocketTestController(WebSocketTestService webSocketTestService) {
        this.webSocketTestService = webSocketTestService;
    }

    @MessageMapping(ApiRoutes.WS_TEST)
    @SendToUser(ApiRoutes.WS_TEST_REPLY)
    public RealtimeEvent<TestConnectionResponse> testConnection(
            @Payload(required = false) TestConnectionRequest request,
            Principal principal
    ) {
        return webSocketTestService.buildTestConnectionEvent(request, principal);
    }
}
