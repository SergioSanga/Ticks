package com.ticks.notification.controller;

import com.ticks.notification.command.input.CreateNotificationInput;
import com.ticks.notification.command.input.DeleteNotificationInput;
import com.ticks.notification.command.input.GetNotificationInput;
import com.ticks.notification.command.input.GetUnreadCountInput;
import com.ticks.notification.command.input.GetUserNotificationsInput;
import com.ticks.notification.command.input.MarkAllAsReadInput;
import com.ticks.notification.command.input.MarkAsReadInput;
import com.ticks.notification.command.notification.CreateNotificationCommand;
import com.ticks.notification.command.notification.DeleteNotificationCommand;
import com.ticks.notification.command.notification.GetNotificationCommand;
import com.ticks.notification.command.notification.GetUnreadCountCommand;
import com.ticks.notification.command.notification.GetUserNotificationsCommand;
import com.ticks.notification.command.notification.MarkAllAsReadCommand;
import com.ticks.notification.command.notification.MarkAsReadCommand;
import com.ticks.notification.config.OpenApiConfig;
import com.ticks.notification.constants.ApiRoutes;
import com.ticks.notification.constants.SecurityConstants;
import com.ticks.notification.dto.request.NotificationCreateRequestDto;
import com.ticks.notification.dto.response.NotificationResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping({ApiRoutes.NOTIFICATIONS, ApiRoutes.NOTIFICATIONS_GATEWAY})
@Tag(name = "Notifications", description = "Notification management endpoints")
@SecurityRequirement(name = OpenApiConfig.USER_ID_SECURITY_SCHEME)
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class NotificationController {

    private final CreateNotificationCommand createNotificationCommand;
    private final GetNotificationCommand getNotificationCommand;
    private final GetUserNotificationsCommand getUserNotificationsCommand;
    private final MarkAsReadCommand markAsReadCommand;
    private final MarkAllAsReadCommand markAllAsReadCommand;
    private final DeleteNotificationCommand deleteNotificationCommand;
    private final GetUnreadCountCommand getUnreadCountCommand;

    public NotificationController(
            CreateNotificationCommand createNotificationCommand,
            GetNotificationCommand getNotificationCommand,
            GetUserNotificationsCommand getUserNotificationsCommand,
            MarkAsReadCommand markAsReadCommand,
            MarkAllAsReadCommand markAllAsReadCommand,
            DeleteNotificationCommand deleteNotificationCommand,
            GetUnreadCountCommand getUnreadCountCommand) {
        this.createNotificationCommand = createNotificationCommand;
        this.getNotificationCommand = getNotificationCommand;
        this.getUserNotificationsCommand = getUserNotificationsCommand;
        this.markAsReadCommand = markAsReadCommand;
        this.markAllAsReadCommand = markAllAsReadCommand;
        this.deleteNotificationCommand = deleteNotificationCommand;
        this.getUnreadCountCommand = getUnreadCountCommand;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a notification", description = "Creates a new notification for a user.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notification created"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<NotificationResponseDto> create(
            @Valid @RequestBody NotificationCreateRequestDto dto,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true, hidden = true)
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        NotificationResponseDto response = createNotificationCommand.execute(new CreateNotificationInput(userId, dto));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping(ApiRoutes.NOTIFICATION_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get a notification", description = "Fetches a notification by its identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notification found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Notification not found")
    })
    public ResponseEntity<NotificationResponseDto> findById(
            @Parameter(in = ParameterIn.PATH, description = "Notification identifier", required = true)
            @PathVariable UUID id,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true, hidden = true)
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(getNotificationCommand.execute(new GetNotificationInput(id, userId)));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get user notifications", description = "Fetches notifications for the authenticated user, with pagination and optional unread filter.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notifications found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<Page<NotificationResponseDto>> findAll(
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true, hidden = true)
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
            @Parameter(in = ParameterIn.QUERY, description = "Pagination parameters")
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @Parameter(in = ParameterIn.QUERY, description = "Filter by unread status")
            @RequestParam(required = false) Boolean unread) {
        return ResponseEntity.ok(getUserNotificationsCommand.execute(
                new GetUserNotificationsInput(userId, pageable, unread)));
    }

    @PatchMapping(ApiRoutes.NOTIFICATION_MARK_READ)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mark notification as read", description = "Marks a single notification as read.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notification marked as read"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Notification not found")
    })
    public ResponseEntity<NotificationResponseDto> markAsRead(
            @Parameter(in = ParameterIn.PATH, description = "Notification identifier", required = true)
            @PathVariable UUID id,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true, hidden = true)
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(markAsReadCommand.execute(new MarkAsReadInput(id, userId)));
    }

    @PatchMapping(ApiRoutes.NOTIFICATION_MARK_ALL_READ)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mark all notifications as read", description = "Marks all notifications for the authenticated user as read.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "All notifications marked as read"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<Void> markAllAsRead(
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true, hidden = true)
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        markAllAsReadCommand.execute(new MarkAllAsReadInput(userId));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(ApiRoutes.NOTIFICATION_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Delete a notification", description = "Soft-deletes a notification by its identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notification deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Notification not found")
    })
    public ResponseEntity<Void> delete(
            @Parameter(in = ParameterIn.PATH, description = "Notification identifier", required = true)
            @PathVariable UUID id,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true, hidden = true)
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        deleteNotificationCommand.execute(new DeleteNotificationInput(id, userId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping(ApiRoutes.NOTIFICATION_UNREAD_COUNT)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get unread count", description = "Returns the number of unread notifications for the authenticated user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Unread count returned"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true, hidden = true)
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        long count = getUnreadCountCommand.execute(new GetUnreadCountInput(userId));
        return ResponseEntity.ok(Map.of("count", count));
    }
}
