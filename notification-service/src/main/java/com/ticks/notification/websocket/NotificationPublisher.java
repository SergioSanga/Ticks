package com.ticks.notification.websocket;

import com.ticks.notification.constants.SecurityConstants;
import com.ticks.notification.dto.response.NotificationResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
public class NotificationPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public NotificationPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publish(UUID userId, NotificationResponseDto notification) {
        try {
            messagingTemplate.convertAndSendToUser(
                    userId.toString(),
                    SecurityConstants.NOTIFICATIONS_DESTINATION,
                    notification);
        } catch (MessagingException exception) {
            log.error(
                    "Failed to publish realtime notification {} to user {}",
                    notification.id(),
                    userId,
                    exception);
        }
    }
}
