package com.ticks.message.websocket.controller;

import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.service.TypingService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

@Controller
public class TypingController {

    private final TypingService typingService;

    public TypingController(TypingService typingService) {
        this.typingService = typingService;
    }

    @MessageMapping(WebSocketRoutes.TYPING_START)
    public void start(@DestinationVariable UUID channelId, Principal principal) {
        typingService.handleTyping(channelId, UUID.fromString(principal.getName()), true);
    }

    @MessageMapping(WebSocketRoutes.TYPING_STOP)
    public void stop(@DestinationVariable UUID channelId, Principal principal) {
        typingService.handleTyping(channelId, UUID.fromString(principal.getName()), false);
    }
}
