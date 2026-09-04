package com.ticks.notification.kafka;

import com.ticks.notification.command.input.CreateNotificationInput;
import com.ticks.notification.command.notification.CreateNotificationCommand;
import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import com.ticks.notification.exception.NonRetryableException;
import com.ticks.notification.kafka.event.NotificationEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationEventHandlerTest {

    @Mock
    private CreateNotificationCommand createNotificationCommand;

    @Mock
    private NotificationEventMetrics metrics;

    private NotificationEventHandler handler;

    @BeforeEach
    void setUp() {
        handler = new NotificationEventHandler(createNotificationCommand, metrics);
    }

    @Test
    void handle_mapsEventToCreateNotificationCommand() {
        UUID recipientId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        NotificationEvent event = new NotificationEvent(
                UUID.randomUUID().toString(),
                "message.mentioned",
                recipientId,
                UUID.randomUUID(),
                workspaceId,
                NotificationTypeEnum.MENTION,
                "You were mentioned",
                "Hello",
                LinkTypeEnum.MESSAGE,
                messageId,
                null,
                LocalDateTime.now(),
                "corr-1",
                "notification.mention.title",
                null,
                null,
                null
        );

        handler.handle(event, "message-events", recipientId.toString());

        ArgumentCaptor<CreateNotificationInput> captor = ArgumentCaptor.forClass(CreateNotificationInput.class);
        verify(createNotificationCommand).execute(captor.capture());
        CreateNotificationInput input = captor.getValue();
        assertThat(input.userId()).isEqualTo(recipientId);
        assertThat(input.sourceEventId()).isEqualTo(event.eventId());
        assertThat(input.request().type()).isEqualTo(NotificationTypeEnum.MENTION);
        assertThat(input.request().workspaceId()).isEqualTo(workspaceId);
        assertThat(input.request().linkId()).isEqualTo(messageId);
        verify(metrics).consumed("message-events", "message.mentioned");
    }

    @Test
    void handle_whenEventMissingId_throwsNonRetryableException() {
        NotificationEvent event = new NotificationEvent(
                null,
                "message.mentioned",
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                NotificationTypeEnum.MENTION,
                "You were mentioned",
                "Hello",
                LinkTypeEnum.MESSAGE,
                UUID.randomUUID(),
                null,
                LocalDateTime.now(),
                null,
                "notification.mention.title",
                null,
                null,
                null
        );

        assertThatThrownBy(() -> handler.handle(event, "message-events", "key"))
                .isInstanceOf(NonRetryableException.class);
    }
}
