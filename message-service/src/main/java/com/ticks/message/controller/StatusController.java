package com.ticks.message.controller;

import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.websocket.service.UserStatusService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.STATUS)
public class StatusController {

    private final UserStatusService userStatusService;

    public StatusController(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
    }

    @GetMapping
    public ResponseEntity<Map<UUID, String>> getStatuses(@RequestParam Set<UUID> userIds) {
        return ResponseEntity.ok(userStatusService.getStatuses(userIds));
    }
}
