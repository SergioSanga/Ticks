package com.ticks.message.websocket.controller;

import com.ticks.message.enums.UserStatus;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.dto.request.StatusRequest;
import com.ticks.message.websocket.security.StompPrincipal;
import com.ticks.message.websocket.service.UserStatusService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

@Controller
public class UserStatusController {

    private final UserStatusService userStatusService;

    public UserStatusController(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
    }

    @MessageMapping(WebSocketRoutes.STATUS)
    public void updateStatus(
            @Payload(required = false) StatusRequest request,
            Principal principal
    ) {
        if (request == null || !request.isValid()) {
            return;
        }

        UUID userId = UUID.fromString(principal.getName());
        userStatusService.updateStatus(userId, UserStatus.valueOf(request.status()));
    }
}
