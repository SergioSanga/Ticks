package com.ticks.notification.kafka;

import com.ticks.notification.constants.KafkaTopics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class DlqListener {

    private static final Logger log = LoggerFactory.getLogger(DlqListener.class);

    private final NotificationEventMetrics metrics;

    public DlqListener(NotificationEventMetrics metrics) {
        this.metrics = metrics;
    }

    @KafkaListener(
            topics = {
                    KafkaTopics.USER_EVENTS_DLQ,
                    KafkaTopics.MESSAGE_EVENTS_DLQ,
                    KafkaTopics.WORKSPACE_EVENTS_DLQ
            },
            groupId = "${spring.kafka.consumer.group-id}-dlq"
    )
    public void handleDlqMessage(
            ConsumerRecord<String, Object> record,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_KEY) String key,
            @Header(value = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String exceptionMessage,
            @Header(value = KafkaHeaders.ORIGINAL_TOPIC, required = false) String originalTopic) {

        log.error("DLQ Message received - Topic: {}, Key: {}, OriginalTopic: {}, Error: {}, Value: {}",
                topic,
                key,
                originalTopic,
                exceptionMessage,
                record.value());
        metrics.sentToDlq(topic);
    }
}
