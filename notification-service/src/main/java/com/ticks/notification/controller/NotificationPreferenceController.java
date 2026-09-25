package com.ticks.notification.controller;

import com.ticks.notification.command.input.GetNotificationPreferenceInput;
import com.ticks.notification.command.input.UpdateNotificationPreferenceInput;
import com.ticks.notification.command.notification.GetNotificationPreferenceCommand;
import com.ticks.notification.command.notification.UpdateNotificationPreferenceCommand;
import com.ticks.notification.constants.ApiRoutes;
import com.ticks.notification.constants.SecurityConstants;
import com.ticks.notification.dto.request.NotificationPreferenceUpdateRequestDto;
import com.ticks.notification.dto.response.NotificationPreferenceResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping({ApiRoutes.NOTIFICATIONS, ApiRoutes.NOTIFICATIONS_GATEWAY})
@PreAuthorize("isAuthenticated()")
public class NotificationPreferenceController {

    private final GetNotificationPreferenceCommand getCommand;
    private final UpdateNotificationPreferenceCommand updateCommand;

    public NotificationPreferenceController(
            GetNotificationPreferenceCommand getCommand,
            UpdateNotificationPreferenceCommand updateCommand) {
        this.getCommand = getCommand;
        this.updateCommand = updateCommand;
    }

    @GetMapping(ApiRoutes.NOTIFICATION_PREFERENCES)
    public ResponseEntity<NotificationPreferenceResponseDto> get(
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
            @PathVariable UUID workspaceId) {
        return ResponseEntity.ok(getCommand.execute(new GetNotificationPreferenceInput(userId, workspaceId)));
    }

    @PatchMapping(ApiRoutes.NOTIFICATION_PREFERENCES)
    public ResponseEntity<NotificationPreferenceResponseDto> update(
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
            @PathVariable UUID workspaceId,
            @Valid @RequestBody NotificationPreferenceUpdateRequestDto request) {
        return ResponseEntity.ok(updateCommand.execute(
            new UpdateNotificationPreferenceInput(userId, workspaceId, request.notifyOnReplies(), request.soundEnabled())));
    }
}
