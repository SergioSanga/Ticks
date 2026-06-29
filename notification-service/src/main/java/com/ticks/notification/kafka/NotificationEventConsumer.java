package com.ticks.notification.kafka;

import com.ticks.notification.constants.KafkaTopics;
import com.ticks.notification.kafka.event.NotificationEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventConsumer {

    private final NotificationEventHandler handler;

    public NotificationEventConsumer(NotificationEventHandler handler) {
        this.handler = handler;
    }

    @KafkaListener(topics = KafkaTopics.USER_EVENTS)
    public void handleUserEvent(
            NotificationEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(value = KafkaHeaders.RECEIVED_KEY, required = false) String key) {
        handler.handle(event, topic, key);
    }

    @KafkaListener(topics = KafkaTopics.MESSAGE_EVENTS)
    public void handleMessageEvent(
            NotificationEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(value = KafkaHeaders.RECEIVED_KEY, required = false) String key) {
        handler.handle(event, topic, key);
    }

    @KafkaListener(topics = KafkaTopics.WORKSPACE_EVENTS)
    public void handleWorkspaceEvent(
            NotificationEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(value = KafkaHeaders.RECEIVED_KEY, required = false) String key) {
        handler.handle(event, topic, key);
    }
}
