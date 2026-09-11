package com.ticks.notification.websocket;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import com.ticks.notification.dto.response.NotificationResponseDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationPublisherTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Test
    void publishSendsDtoToUsersNotificationQueue() {
        UUID userId = UUID.randomUUID();
        NotificationResponseDto notification = notification(userId);

        new NotificationPublisher(messagingTemplate).publish(userId, notification);

        verify(messagingTemplate).convertAndSendToUser(
                userId.toString(), "/queue/notifications", notification);
    }

    @Test
    void publishDoesNotPropagateMessagingFailure() {
        UUID userId = UUID.randomUUID();
        NotificationResponseDto notification = notification(userId);
        doThrow(new MessageDeliveryException("broker unavailable"))
                .when(messagingTemplate)
                .convertAndSendToUser(userId.toString(), "/queue/notifications", notification);

        assertThatCode(() -> new NotificationPublisher(messagingTemplate).publish(userId, notification))
                .doesNotThrowAnyException();
    }

    private NotificationResponseDto notification(UUID userId) {
        return new NotificationResponseDto(
                UUID.randomUUID(),
                userId,
                UUID.randomUUID(),
                NotificationTypeEnum.MESSAGE,
                "Title",
                "Message",
                LinkTypeEnum.MESSAGE,
                UUID.randomUUID(),
                false,
                null,
                LocalDateTime.now(),
                null);
    }
}
