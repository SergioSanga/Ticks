package com.ticks.notification.service.impl;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import com.ticks.notification.dto.request.NotificationCreateRequestDto;
import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.entity.NotificationEntity;
import com.ticks.notification.exception.ForbiddenException;
import com.ticks.notification.exception.NotFoundException;
import com.ticks.notification.mapper.NotificationMapper;
import com.ticks.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationMapper notificationMapper;

    private NotificationServiceImpl service;

    private UUID userId;
    private UUID otherUserId;
    private UUID notificationId;
    private UUID workspaceId;
    private NotificationEntity entity;
    private NotificationResponseDto responseDto;

    @BeforeEach
    void setUp() {
        service = new NotificationServiceImpl(notificationRepository, notificationMapper);

        userId = UUID.randomUUID();
        otherUserId = UUID.randomUUID();
        notificationId = UUID.randomUUID();
        workspaceId = UUID.randomUUID();

        entity = buildNotification(notificationId, userId, false);

        responseDto = new NotificationResponseDto(
                notificationId, userId, workspaceId,
                NotificationTypeEnum.MESSAGE, "Test Title", "Test Message",
                LinkTypeEnum.CHANNEL, entity.getLinkId(),
                false, null, entity.getCreatedAt(), null
        );

        lenient().when(notificationMapper.toResponse(any())).thenReturn(responseDto);
    }

    @Test
    void create_savesEntityAndReturnsDto() {
        NotificationCreateRequestDto dto = new NotificationCreateRequestDto(
                NotificationTypeEnum.MESSAGE, "Test Title", "Test Message",
                LinkTypeEnum.CHANNEL, entity.getLinkId(), workspaceId
        );

        when(notificationRepository.save(any())).thenReturn(entity);

        NotificationResponseDto result = service.create(userId, dto);

        ArgumentCaptor<NotificationEntity> captor = ArgumentCaptor.forClass(NotificationEntity.class);
        verify(notificationRepository).save(captor.capture());
        NotificationEntity saved = captor.getValue();

        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getWorkspaceId()).isEqualTo(workspaceId);
        assertThat(saved.getType()).isEqualTo(NotificationTypeEnum.MESSAGE);
        assertThat(saved.getTitle()).isEqualTo("Test Title");
        assertThat(saved.getMessage()).isEqualTo("Test Message");
        assertThat(saved.getLinkType()).isEqualTo(LinkTypeEnum.CHANNEL);
        assertThat(saved.getRead()).isFalse();
        assertThat(saved.getId()).isNotNull();

        assertThat(result).isEqualTo(responseDto);
    }

    @Test
    void createFromEvent_whenEventAlreadyProcessed_returnsExistingNotification() {
        String sourceEventId = UUID.randomUUID().toString();
        when(notificationRepository.findBySourceEventId(sourceEventId)).thenReturn(Optional.of(entity));

        NotificationCreateRequestDto dto = new NotificationCreateRequestDto(
                NotificationTypeEnum.MESSAGE, "Test Title", "Test Message",
                LinkTypeEnum.CHANNEL, entity.getLinkId(), workspaceId
        );

        NotificationResponseDto result = service.createFromEvent(userId, sourceEventId, dto);

        assertThat(result).isEqualTo(responseDto);
        verify(notificationRepository).findBySourceEventId(sourceEventId);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void createFromEvent_whenNewEvent_savesSourceEventId() {
        String sourceEventId = UUID.randomUUID().toString();
        when(notificationRepository.findBySourceEventId(sourceEventId)).thenReturn(Optional.empty());
        when(notificationRepository.save(any())).thenReturn(entity);

        NotificationCreateRequestDto dto = new NotificationCreateRequestDto(
                NotificationTypeEnum.MESSAGE, "Test Title", "Test Message",
                LinkTypeEnum.CHANNEL, entity.getLinkId(), workspaceId
        );

        service.createFromEvent(userId, sourceEventId, dto);

        ArgumentCaptor<NotificationEntity> captor = ArgumentCaptor.forClass(NotificationEntity.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getSourceEventId()).isEqualTo(sourceEventId);
    }

    @Test
    void findById_whenOwner_returnsDto() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.of(entity));

        NotificationResponseDto result = service.findById(notificationId, userId);

        assertThat(result).isEqualTo(responseDto);
    }

    @Test
    void findById_whenNotOwner_throwsForbidden() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.findById(notificationId, otherUserId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void findById_whenNotFound_throwsNotFound() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(notificationId, userId))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void findAllByUser_withoutUnread_returnsAll() {
        Page<NotificationEntity> page = new PageImpl<>(List.of(entity));
        Pageable pageable = Pageable.ofSize(10);
        when(notificationRepository.findByUserIdAndDeletedFalse(userId, pageable))
                .thenReturn(page);

        Page<NotificationResponseDto> result = service.findAllByUser(userId, pageable, null);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0)).isEqualTo(responseDto);
        verify(notificationRepository).findByUserIdAndDeletedFalse(userId, pageable);
    }

    @Test
    void findAllByUser_withUnreadTrue_returnsOnlyUnread() {
        Page<NotificationEntity> page = new PageImpl<>(List.of(entity));
        Pageable pageable = Pageable.ofSize(10);
        when(notificationRepository.findByUserIdAndDeletedFalseAndReadFalse(userId, pageable))
                .thenReturn(page);

        Page<NotificationResponseDto> result = service.findAllByUser(userId, pageable, true);

        assertThat(result.getContent()).hasSize(1);
        verify(notificationRepository).findByUserIdAndDeletedFalseAndReadFalse(userId, pageable);
    }

    @Test
    void markAsRead_whenOwner_marksAsRead() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.of(entity));
        when(notificationRepository.save(any())).thenReturn(entity);

        NotificationResponseDto result = service.markAsRead(notificationId, userId);

        assertThat(entity.getRead()).isTrue();
        assertThat(entity.getReadAt()).isNotNull();
        verify(notificationRepository).save(entity);
        assertThat(result).isEqualTo(responseDto);
    }

    @Test
    void markAsRead_whenNotOwner_throwsForbidden() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.markAsRead(notificationId, otherUserId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void markAsRead_whenNotFound_throwsNotFound() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markAsRead(notificationId, userId))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void markAllAsRead_marksAllUnreadAsRead() {
        NotificationEntity readEntity = buildNotification(UUID.randomUUID(), userId, true);

        NotificationEntity unreadEntity = buildNotification(UUID.randomUUID(), userId, false);

        when(notificationRepository.findByUserIdAndDeletedFalse(userId, Pageable.unpaged()))
                .thenReturn(new PageImpl<>(List.of(readEntity, unreadEntity)));
        when(notificationRepository.save(any())).thenReturn(unreadEntity);

        service.markAllAsRead(userId);

        verify(notificationRepository).save(unreadEntity);
        assertThat(unreadEntity.getRead()).isTrue();
        assertThat(unreadEntity.getReadAt()).isNotNull();
    }

    @Test
    void delete_whenOwner_softDeletes() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.of(entity));

        service.delete(notificationId, userId);

        assertThat(entity.getDeleted()).isTrue();
        assertThat(entity.getDeletedAt()).isNotNull();
        verify(notificationRepository).save(entity);
    }

    @Test
    void delete_whenNotOwner_throwsForbidden() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.delete(notificationId, otherUserId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void delete_whenNotFound_throwsNotFound() {
        when(notificationRepository.findByIdAndDeletedFalse(notificationId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(notificationId, userId))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getUnreadCount_returnsCorrectCount() {
        when(notificationRepository.countByUserIdAndReadFalseAndDeletedFalse(userId))
                .thenReturn(3L);

        long count = service.getUnreadCount(userId);

        assertThat(count).isEqualTo(3);
        verify(notificationRepository).countByUserIdAndReadFalseAndDeletedFalse(userId);
    }

    private NotificationEntity buildNotification(UUID id, UUID userId, boolean read) {
        NotificationEntity notification = new NotificationEntity(
                id,
                userId,
                workspaceId,
                NotificationTypeEnum.MESSAGE,
                "Test Title",
                "Test Message",
                LinkTypeEnum.CHANNEL,
                UUID.randomUUID()
        );
        if (read) {
            notification.markAsRead(LocalDateTime.now());
        }
        return notification;
    }
}
