package com.ticks.notification.service.impl;

import com.ticks.notification.dto.request.NotificationCreateRequestDto;
import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.entity.NotificationEntity;
import com.ticks.notification.exception.ForbiddenException;
import com.ticks.notification.exception.NotFoundException;
import com.ticks.notification.i18n.MessageManager;
import com.ticks.notification.mapper.NotificationMapper;
import com.ticks.notification.repository.NotificationRepository;
import com.ticks.notification.service.NotificationService;
import com.ticks.notification.websocket.NotificationPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final MessageManager messageManager;
    private final NotificationPublisher notificationPublisher;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   NotificationMapper notificationMapper,
                                   MessageManager messageManager,
                                   NotificationPublisher notificationPublisher) {
        this.notificationRepository = notificationRepository;
        this.notificationMapper = notificationMapper;
        this.messageManager = messageManager;
        this.notificationPublisher = notificationPublisher;
    }

    @Override
    public NotificationResponseDto create(UUID userId, NotificationCreateRequestDto dto) {
        return createNotification(userId, null, dto);
    }

    @Override
    public NotificationResponseDto createFromEvent(UUID userId, String sourceEventId, NotificationCreateRequestDto dto) {
        return notificationRepository.findBySourceEventId(sourceEventId)
                .map(this::toResponse)
                .orElseGet(() -> createNotification(userId, sourceEventId, dto));
    }

    private NotificationResponseDto createNotification(UUID userId, String sourceEventId, NotificationCreateRequestDto dto) {
        NotificationEntity notification = new NotificationEntity(
                UUID.randomUUID(),
                userId,
                dto.workspaceId(),
                sourceEventId,
                dto.type(),
                dto.title(),
                dto.message(),
                dto.linkType(),
                dto.linkId(),
                dto.actorUserId(),
                dto.conversationId(),
                dto.titleKey(),
                dto.titleArgs(),
                dto.messageKey(),
                dto.messageArgs(),
                dto.threadId(),
                dto.replyId(),
                dto.threadPreview(),
                dto.replyPreview(),
                dto.conversationName()
        );

        NotificationEntity saved = notificationRepository.save(notification);
        NotificationResponseDto response = toResponse(saved);
        notificationPublisher.publish(userId, response);
        return response;
    }

    @Override
    public NotificationResponseDto findById(UUID id, UUID userId) {
        NotificationEntity notification = notificationRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("error.notification.not_found"));

        if (!notification.getUserId().equals(userId)) {
            throw new ForbiddenException("error.notification.not_authorized");
        }

        return toResponse(notification);
    }

    @Override
    public Page<NotificationResponseDto> findAllByUser(UUID userId, Pageable pageable, Boolean unread) {
        if (Boolean.TRUE.equals(unread)) {
            return notificationRepository.findUnreadByUserId(userId, pageable)
                    .map(this::toResponse);
        }
        if (Boolean.FALSE.equals(unread)) {
            return notificationRepository.findReadByUserId(userId, pageable)
                    .map(this::toResponse);
        }
        return notificationRepository.findByUserIdAndDeletedFalse(userId, pageable)
                .map(this::toResponse);
    }

    @Override
    public NotificationResponseDto markAsRead(UUID id, UUID userId) {
        NotificationEntity notification = notificationRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("error.notification.not_found"));

        if (!notification.getUserId().equals(userId)) {
            throw new ForbiddenException("error.notification.not_authorized");
        }

        notification.markAsRead(LocalDateTime.now());

        NotificationEntity saved = notificationRepository.save(notification);
        return toResponse(saved);
    }

    @Override
    public void markAllAsRead(UUID userId) {
        Page<NotificationEntity> unread = notificationRepository.findByUserIdAndDeletedFalse(userId, Pageable.unpaged());
        for (NotificationEntity notification : unread) {
            if (!notification.getRead()) {
                notification.markAsRead(LocalDateTime.now());
                notificationRepository.save(notification);
            }
        }
    }

    @Override
    public void delete(UUID id, UUID userId) {
        NotificationEntity notification = notificationRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("error.notification.not_found"));

        if (!notification.getUserId().equals(userId)) {
            throw new ForbiddenException("error.notification.not_authorized");
        }

        notification.softDelete(LocalDateTime.now());
        notificationRepository.save(notification);
        log.info("Soft-deleted notification {} for user {}", id, userId);
    }

    @Override
    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalseAndDeletedFalse(userId);
    }

    private NotificationResponseDto toResponse(NotificationEntity notification) {
        NotificationResponseDto dto = notificationMapper.toResponse(notification);
        return new NotificationResponseDto(
                dto.id(),
                dto.userId(),
                dto.workspaceId(),
                dto.type(),
                resolve(notification.getTitleKey(), notification.getTitleArgs(), dto.title()),
                resolve(notification.getMessageKey(), notification.getMessageArgs(), dto.message()),
                notification.getTitleKey(),
                dto.linkType(),
                dto.linkId(),
                dto.actorUserId(),
                dto.conversationId(),
                dto.read(),
                dto.readAt(),
                dto.createdAt(),
                dto.updatedAt(),
                dto.threadId(),
                dto.replyId(),
                dto.threadPreview(),
                dto.replyPreview(),
                dto.conversationName()
        );
    }

    private String resolve(String key, List<String> args, String fallback) {
        if (key == null || key.isBlank()) {
            return fallback;
        }
        Object[] argArray = args == null ? null : args.toArray();
        return messageManager.getMessage(key, argArray);
    }
}
