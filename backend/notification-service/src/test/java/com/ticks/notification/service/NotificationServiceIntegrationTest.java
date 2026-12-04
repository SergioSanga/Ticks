package com.ticks.notification.service;

import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.entity.NotificationEntity;
import com.ticks.notification.exception.ForbiddenException;
import com.ticks.notification.exception.NotFoundException;
import com.ticks.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class NotificationServiceIntegrationTest {

    @Container
    static MongoDBContainer mongodb = new MongoDBContainer("mongo:7");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongodb::getReplicaSetUrl);
    }

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    private UUID ownerId;
    private UUID otherId;
    private UUID notificationId;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
        ownerId = UUID.randomUUID();
        otherId = UUID.randomUUID();

        notificationId = UUID.randomUUID();
        var entity = buildNotification(notificationId, ownerId, "Test Notification", false);
        notificationRepository.save(entity);
    }

    @Test
    void findById_whenOwner_returnsNotification() {
        NotificationResponseDto result = notificationService.findById(notificationId, ownerId);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(notificationId);
        assertThat(result.userId()).isEqualTo(ownerId);
    }

    @Test
    void findById_whenNotOwner_throwsForbidden() {
        assertThatThrownBy(() -> notificationService.findById(notificationId, otherId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void findById_whenNotFound_throwsNotFound() {
        assertThatThrownBy(() -> notificationService.findById(UUID.randomUUID(), ownerId))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void findAllByUser_withoutUnread_returnsAll() {
        Page<NotificationResponseDto> result = notificationService.findAllByUser(ownerId, Pageable.ofSize(10), null);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void findAllByUser_withUnreadTrue_returnsOnlyUnread() {
        var read = buildNotification(UUID.randomUUID(), ownerId, "Read notification", true);
        notificationRepository.save(read);

        Page<NotificationResponseDto> result = notificationService.findAllByUser(ownerId, Pageable.ofSize(10), true);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).id()).isEqualTo(notificationId);
    }

    @Test
    void markAsRead_whenOwner_marksAsRead() {
        NotificationResponseDto result = notificationService.markAsRead(notificationId, ownerId);

        assertThat(result.read()).isTrue();
        assertThat(result.readAt()).isNotNull();
    }

    @Test
    void markAsRead_whenNotOwner_throwsForbidden() {
        assertThatThrownBy(() -> notificationService.markAsRead(notificationId, otherId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void delete_whenOwner_softDeletes() {
        notificationService.delete(notificationId, ownerId);

        var deleted = notificationRepository.findByIdAndDeletedFalse(notificationId);
        assertThat(deleted).isEmpty();
    }

    @Test
    void delete_whenNotOwner_throwsForbidden() {
        assertThatThrownBy(() -> notificationService.delete(notificationId, otherId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getUnreadCount_returnsCorrectCount() {
        long count = notificationService.getUnreadCount(ownerId);

        assertThat(count).isEqualTo(1);
    }

    private NotificationEntity buildNotification(UUID id, UUID userId, String title, boolean read) {
        NotificationEntity notification = new NotificationEntity(id, userId, null, null, title, null, null, null);
        if (read) {
            notification.markAsRead(LocalDateTime.now());
        }
        return notification;
    }
}
