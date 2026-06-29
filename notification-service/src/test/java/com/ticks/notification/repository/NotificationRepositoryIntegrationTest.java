package com.ticks.notification.repository;

import com.ticks.notification.entity.NotificationEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
@Testcontainers
@ActiveProfiles("test")
class NotificationRepositoryIntegrationTest {

    @Container
    static MongoDBContainer mongodb = new MongoDBContainer("mongo:7");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongodb::getReplicaSetUrl);
    }

    @Autowired
    private NotificationRepository repository;

    private UUID userIdA;
    private UUID userIdB;
    private UUID existingId;
    private UUID deletedId;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        userIdA = UUID.randomUUID();
        userIdB = UUID.randomUUID();
        existingId = UUID.randomUUID();
        deletedId = UUID.randomUUID();

        var active = new NotificationEntity();
        active.setId(existingId);
        active.setUserId(userIdA);
        active.setTitle("Active");
        active.setRead(false);
        repository.save(active);

        var deleted = new NotificationEntity();
        deleted.setId(deletedId);
        deleted.setUserId(userIdA);
        deleted.setTitle("Deleted");
        deleted.setDeleted(true);
        deleted.setDeletedAt(LocalDateTime.now());
        repository.save(deleted);
    }

    @Test
    void findByIdAndDeletedFalse_whenExistsAndNotDeleted_returnsEntity() {
        Optional<NotificationEntity> result = repository.findByIdAndDeletedFalse(existingId);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(existingId);
        assertThat(result.get().getDeleted()).isFalse();
    }

    @Test
    void findByIdAndDeletedFalse_whenDeleted_returnsEmpty() {
        Optional<NotificationEntity> result = repository.findByIdAndDeletedFalse(deletedId);

        assertThat(result).isEmpty();
    }

    @Test
    void findByIdAndDeletedFalse_whenNotFound_returnsEmpty() {
        Optional<NotificationEntity> result = repository.findByIdAndDeletedFalse(UUID.randomUUID());

        assertThat(result).isEmpty();
    }

    @Test
    void findByUserIdAndDeletedFalse_returnsPageExcludingDeleted() {
        Page<NotificationEntity> result = repository.findByUserIdAndDeletedFalse(userIdA, Pageable.ofSize(10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(existingId);
    }

    @Test
    void findByUserIdAndDeletedFalseAndReadFalse_returnsOnlyUnread() {
        var read = new NotificationEntity();
        read.setId(UUID.randomUUID());
        read.setUserId(userIdA);
        read.setTitle("Read");
        read.setRead(true);
        repository.save(read);

        Page<NotificationEntity> result = repository.findByUserIdAndDeletedFalseAndReadFalse(userIdA, Pageable.ofSize(10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(existingId);
    }

    @Test
    void countByUserIdAndReadFalseAndDeletedFalse_returnsCorrectCount() {
        var unread = new NotificationEntity();
        unread.setId(UUID.randomUUID());
        unread.setUserId(userIdA);
        unread.setTitle("Unread 2");
        unread.setRead(false);
        repository.save(unread);

        long count = repository.countByUserIdAndReadFalseAndDeletedFalse(userIdA);

        assertThat(count).isEqualTo(2);
    }
}
