package com.ticks.message.websocket.controller;

import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.dto.response.PresenceResponse;
import com.ticks.message.websocket.service.UserStatusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.PRESENCE)
@Tag(name = "Presence", description = "Real-time user presence endpoints")
@SecurityRequirement(name = OpenApiConfig.USER_ID_SECURITY_SCHEME)
public class PresenceController {

    private final UserStatusService userStatusService;

    public PresenceController(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
    }

    @GetMapping
    @Operation(summary = "Get presence statuses for multiple users")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Statuses returned"),
        @ApiResponse(responseCode = "400", description = "No user IDs provided")
    })
    public ResponseEntity<PresenceResponse> getStatuses(
            @Parameter(in = ParameterIn.QUERY, description = "Comma-separated list of user IDs", required = true)
            @RequestParam Set<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(new PresenceResponse(userStatusService.getStatuses(userIds)));
    }
}
