package com.ticks.auth.service;

import com.ticks.auth.constant.KafkaTopics;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.event.NotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
public class UserEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public UserEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishRegistered(UserResponse user) {
        publish(user, KafkaTopics.USER_REGISTERED, "EVENT", "Welcome to Ticks", "Your account is ready.",
                "notification.welcome.title", "notification.welcome.message");
    }

    public void publishUpdated(UserResponse user) {
        publish(user, KafkaTopics.USER_UPDATED, "PROFILE", "Profile updated", "Your account information was updated.",
                "notification.profileUpdated.title", "notification.profileUpdated.message");
    }

    public void publishDeleted(UUID userId) {
        NotificationEvent event = new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.USER_DELETED,
                userId,
                userId,
                null,
                "EVENT",
                "Account deleted",
                "Your account was deleted.",
                null,
                null,
                null,
                LocalDateTime.now(),
                null,
                "notification.accountDeleted.title",
                null,
                "notification.accountDeleted.message",
                null
        );
        send(userId.toString(), event);
    }

    private void publish(UserResponse user, String eventType, String notificationType, String title, String message, String titleKey, String messageKey) {
        NotificationEvent event = new NotificationEvent(
                UUID.randomUUID().toString(),
                eventType,
                user.id(),
                user.id(),
                null,
                notificationType,
                title,
                message,
                null,
                null,
                null,
                LocalDateTime.now(),
                null,
                titleKey,
                null,
                messageKey,
                null
        );
        send(user.id().toString(), event);
    }

    private void send(String key, NotificationEvent event) {
        kafkaTemplate.send(KafkaTopics.USER_EVENTS, key, event);
        log.info("Published user notification event eventId={} eventType={} key={}",
                event.eventId(), event.eventType(), key);
    }
}
