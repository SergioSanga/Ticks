package com.ticks.notification.service.impl;

import com.ticks.notification.dto.request.NotificationCreateRequestDto;
import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.entity.NotificationEntity;
import com.ticks.notification.exception.ForbiddenException;
import com.ticks.notification.exception.NotFoundException;
import com.ticks.notification.mapper.NotificationMapper;
import com.ticks.notification.repository.NotificationRepository;
import com.ticks.notification.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;

    public NotificationServiceImpl(NotificationRepository notificationRepository, NotificationMapper notificationMapper) {
        this.notificationRepository = notificationRepository;
        this.notificationMapper = notificationMapper;
    }

    @Override
    public NotificationResponseDto create(UUID userId, NotificationCreateRequestDto dto) {
        NotificationEntity notification = new NotificationEntity();
        notification.setId(UUID.randomUUID());
        notification.setUserId(userId);
        notification.setWorkspaceId(dto.workspaceId());
        notification.setType(dto.type());
        notification.setTitle(dto.title());
        notification.setMessage(dto.message());
        notification.setLinkType(dto.linkType());
        notification.setLinkId(dto.linkId());
        notification.setRead(false);

        NotificationEntity saved = notificationRepository.save(notification);
        return notificationMapper.toResponse(saved);
    }

    @Override
    public NotificationResponseDto findById(UUID id, UUID userId) {
        NotificationEntity notification = notificationRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("error.notification.not_found"));

        if (!notification.getUserId().equals(userId)) {
            throw new ForbiddenException("error.notification.not_authorized");
        }

        return notificationMapper.toResponse(notification);
    }

    @Override
    public Page<NotificationResponseDto> findAllByUser(UUID userId, Pageable pageable, Boolean unread) {
        if (Boolean.TRUE.equals(unread)) {
            return notificationRepository.findByUserIdAndDeletedFalseAndReadFalse(userId, pageable)
                    .map(notificationMapper::toResponse);
        }
        return notificationRepository.findByUserIdAndDeletedFalse(userId, pageable)
                .map(notificationMapper::toResponse);
    }

    @Override
    public NotificationResponseDto markAsRead(UUID id, UUID userId) {
        NotificationEntity notification = notificationRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("error.notification.not_found"));

        if (!notification.getUserId().equals(userId)) {
            throw new ForbiddenException("error.notification.not_authorized");
        }

        notification.setRead(true);
        notification.setReadAt(LocalDateTime.now());

        NotificationEntity saved = notificationRepository.save(notification);
        return notificationMapper.toResponse(saved);
    }

    @Override
    public void markAllAsRead(UUID userId) {
        Page<NotificationEntity> unread = notificationRepository.findByUserIdAndDeletedFalse(userId, Pageable.unpaged());
        for (NotificationEntity notification : unread) {
            if (!notification.getRead()) {
                notification.setRead(true);
                notification.setReadAt(LocalDateTime.now());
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

        notification.setDeleted(true);
        notification.setDeletedAt(LocalDateTime.now());
        notificationRepository.save(notification);
        log.info("Soft-deleted notification {} for user {}", id, userId);
    }

    @Override
    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalseAndDeletedFalse(userId);
    }
}
