package com.ticks.message.controller;

import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.service.UserBlockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@Tag(name = "User Blocks", description = "User-level block management. A block prevents direct messages between two users in either direction.")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class UserBlockController {

    private final com.ticks.message.service.UserBlockService userBlockService;

    public UserBlockController(com.ticks.message.service.UserBlockService userBlockService) {
        this.userBlockService = userBlockService;
    }

    @PostMapping(ApiRoutes.BLOCK_BY_USER)
    @Operation(summary = "Block a user", description = "Blocks a user. Direct messages between both users are rejected while the block exists.")
    public ResponseEntity<Void> block(
            @Parameter(in = ParameterIn.PATH, description = "User ID to block") @PathVariable UUID blockedUserId,
            @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        userBlockService.block(userId, blockedUserId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @DeleteMapping(ApiRoutes.BLOCK_BY_USER)
    @Operation(summary = "Unblock a user", description = "Removes the block the current user has on the target user.")
    public ResponseEntity<Void> unblock(
            @Parameter(in = ParameterIn.PATH, description = "User ID to unblock") @PathVariable UUID blockedUserId,
            @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        userBlockService.unblock(userId, blockedUserId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping(ApiRoutes.BLOCK_BY_USER)
    @Operation(summary = "Check block status", description = "Returns whether there is a block between the current user and the target user in either direction.")
    public ResponseEntity<Map<String, Boolean>> blockStatus(
            @Parameter(in = ParameterIn.PATH, description = "Other user ID") @PathVariable UUID blockedUserId,
            @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        boolean blocked = userBlockService.isBlockedBetween(userId, blockedUserId);
        return ResponseEntity.ok(Map.of("blocked", blocked));
    }

    @GetMapping(ApiRoutes.BLOCKS)
    @Operation(summary = "List blocked users", description = "Returns the IDs of the users blocked by the current user.")
    public ResponseEntity<List<UUID>> listBlocked(
            @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        return ResponseEntity.ok(userBlockService.getBlockedUserIds(userId));
    }
}
