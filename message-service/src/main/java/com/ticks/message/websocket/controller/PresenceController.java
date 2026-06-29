package com.ticks.message.websocket.controller;

import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.dto.response.PresenceResponse;
import com.ticks.message.websocket.service.UserStatusService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.PRESENCE)
public class PresenceController {

    private final UserStatusService userStatusService;

    public PresenceController(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
    }

    @GetMapping
    public ResponseEntity<PresenceResponse> getStatuses(@RequestParam Set<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(new PresenceResponse(userStatusService.getStatuses(userIds)));
    }
}
