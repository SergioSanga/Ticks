package com.ticks.notification.kafka;

import com.ticks.notification.command.input.CreateNotificationInput;
import com.ticks.notification.command.notification.CreateNotificationCommand;
import com.ticks.notification.dto.request.NotificationCreateRequestDto;
import com.ticks.notification.exception.NonRetryableException;
import com.ticks.notification.kafka.event.NotificationEvent;
import com.ticks.notification.service.NotificationPreferenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotificationEventHandler {

    private final CreateNotificationCommand createNotificationCommand;
    private final NotificationEventMetrics metrics;
    private final NotificationPreferenceService notificationPreferenceService;

    @Autowired
    public NotificationEventHandler(CreateNotificationCommand createNotificationCommand,
                                    NotificationEventMetrics metrics,
                                    NotificationPreferenceService notificationPreferenceService) {
        this.createNotificationCommand = createNotificationCommand;
        this.metrics = metrics;
        this.notificationPreferenceService = notificationPreferenceService;
    }

    public NotificationEventHandler(CreateNotificationCommand createNotificationCommand, NotificationEventMetrics metrics) {
        this(createNotificationCommand, metrics, null);
    }

    public void handle(NotificationEvent event, String topic, String key) {
        validate(event, topic, key);

        try {
            if (isReplySuppressed(event)) {
                metrics.consumed(topic, event.eventType());
                log.info("Notification event suppressed by preference eventId={} recipientUserId={} workspaceId={}",
                    event.eventId(), event.recipientUserId(), event.workspaceId());
                return;
            }
            NotificationCreateRequestDto request = new NotificationCreateRequestDto(
                    event.notificationType(),
                    event.title(),
                    event.message(),
                    event.titleKey(),
                    event.titleArgs(),
                    event.messageKey(),
                    event.messageArgs(),
                    event.linkType(),
                    event.linkId(),
                    event.workspaceId(),
                    event.actorUserId(),
                    event.conversationId(),
                    event.threadId(),
                    event.replyId(),
                    event.threadPreview(),
                    event.replyPreview(),
                    event.conversationName()
            );

            createNotificationCommand.execute(new CreateNotificationInput(
                    event.recipientUserId(),
                    request,
                    event.eventId()
            ));

            metrics.consumed(topic, event.eventType());
            log.info("Notification event consumed eventId={} eventType={} topic={} key={} correlationId={}",
                    event.eventId(), event.eventType(), topic, key, event.correlationId());
        } catch (RuntimeException ex) {
            metrics.failed(topic, event.eventType());
            log.error("Notification event failed eventId={} eventType={} topic={} key={} correlationId={} error={}",
                    event.eventId(), event.eventType(), topic, key, event.correlationId(), ex.getMessage());
            throw ex;
        }
    }

    private boolean isReplySuppressed(NotificationEvent event) {
        return "message-reply.created".equals(event.eventType())
            && notificationPreferenceService != null
            && !notificationPreferenceService.shouldNotifyOnReplies(
                event.recipientUserId(), event.workspaceId());
    }

    private void validate(NotificationEvent event, String topic, String key) {
        if (event == null) {
            throw new NonRetryableException("Kafka notification event payload is required");
        }
        if (isBlank(event.eventId())) {
            throw new NonRetryableException("Kafka notification eventId is required");
        }
        if (isBlank(event.eventType())) {
            throw new NonRetryableException("Kafka notification eventType is required");
        }
        if (event.recipientUserId() == null) {
            throw new NonRetryableException("Kafka notification recipientUserId is required");
        }
        if (event.notificationType() == null) {
            throw new NonRetryableException("Kafka notification notificationType is required");
        }
        if (isBlank(event.title()) && isBlank(event.titleKey())) {
            throw new NonRetryableException("Kafka notification title is required");
        }
        log.debug("Validated notification event eventId={} eventType={} topic={} key={} correlationId={}",
                event.eventId(), event.eventType(), topic, key, event.correlationId());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
