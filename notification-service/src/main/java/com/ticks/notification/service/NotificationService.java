package com.ticks.notification.service;

import com.ticks.notification.dto.request.NotificationCreateRequestDto;
import com.ticks.notification.dto.response.NotificationResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface NotificationService {

    /**
     * Creates a new notification for a user.
     *
     * @param userId the recipient user's UUID
     * @param dto    the notification creation payload
     * @return the created notification
     */
    NotificationResponseDto create(UUID userId, NotificationCreateRequestDto dto);

    NotificationResponseDto createFromEvent(UUID userId, String sourceEventId, NotificationCreateRequestDto dto);

    /**
     * Finds a notification by its ID, verifying ownership.
     *
     * @param id     the notification UUID
     * @param userId the requesting user's UUID
     * @return the notification if found and owned by the user
     * @throws com.ticks.notification.exception.NotFoundException if not found or not owned
     */
    NotificationResponseDto findById(UUID id, UUID userId);

    /**
     * Returns a paginated list of non-deleted notifications for a user.
     *
     * @param userId   the user's UUID
     * @param pageable pagination parameters
     * @param unread   optional — when true, only unread notifications
     * @return a page of notifications
     */
    Page<NotificationResponseDto> findAllByUser(UUID userId, Pageable pageable, Boolean unread);

    /**
     * Marks a single notification as read.
     *
     * @param id     the notification UUID
     * @param userId the requesting user's UUID
     * @return the updated notification
     * @throws com.ticks.notification.exception.NotFoundException if not found or not owned
     */
    NotificationResponseDto markAsRead(UUID id, UUID userId);

    /**
     * Marks all non-deleted notifications for a user as read.
     *
     * @param userId the user's UUID
     */
    void markAllAsRead(UUID userId);

    /**
     * Soft-deletes a notification (sets {@code deleted = true}).
     *
     * @param id     the notification UUID
     * @param userId the requesting user's UUID
     * @throws com.ticks.notification.exception.NotFoundException if not found or not owned
     */
    void delete(UUID id, UUID userId);

    /**
     * Returns the count of unread, non-deleted notifications for a user.
     *
     * @param userId the user's UUID
     * @return the unread count
     */
    long getUnreadCount(UUID userId);
}
