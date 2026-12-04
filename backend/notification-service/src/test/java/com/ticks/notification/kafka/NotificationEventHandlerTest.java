package com.ticks.notification.kafka;

import com.ticks.notification.command.input.CreateNotificationInput;
import com.ticks.notification.command.notification.CreateNotificationCommand;
import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import com.ticks.notification.dto.request.NotificationCreateRequestDto;
import com.ticks.notification.exception.NonRetryableException;
import com.ticks.notification.kafka.event.NotificationEvent;
import com.ticks.notification.service.NotificationPreferenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationEventHandlerTest {

    @Mock
    private CreateNotificationCommand createNotificationCommand;

    @Mock
    private NotificationEventMetrics metrics;

    @Mock
    private NotificationPreferenceService notificationPreferenceService;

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

    private NotificationEvent baseEvent(String eventType) {
        return new NotificationEvent(
                UUID.randomUUID().toString(),
                eventType,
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
                "corr-1",
                "notification.mention.title",
                null,
                null,
                null
        );
    }

    private NotificationEvent replyEvent() {
        UUID threadId = UUID.randomUUID();
        return new NotificationEvent(
                UUID.randomUUID().toString(),
                "message-reply.created",
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                NotificationTypeEnum.MESSAGE,
                "New reply",
                "Reply preview",
                LinkTypeEnum.MESSAGE,
                threadId,
                UUID.randomUUID(),
                LocalDateTime.now(),
                "corr-reply-1",
                "notification.reply.title",
                List.of("Alice"),
                "notification.reply.message",
                List.of("Bob"),
                threadId,
                UUID.randomUUID(),
                "Thread preview",
                "Reply preview",
                "General"
        );
    }

    private NotificationEventHandler handlerWithPreferenceService() {
        return new NotificationEventHandler(createNotificationCommand, metrics, notificationPreferenceService);
    }


    @Test
    void handle_whenReplyEventAndNotifyOnRepliesFalse_suppressesNotificationButCountsConsumed() {
        NotificationEvent event = replyEvent();
        when(notificationPreferenceService.shouldNotifyOnReplies(event.recipientUserId(), event.workspaceId()))
                .thenReturn(false);

        assertThatCode(() -> handlerWithPreferenceService().handle(event, "message-events", "key"))
                .doesNotThrowAnyException();

        verifyNoInteractions(createNotificationCommand);
        verify(metrics).consumed("message-events", "message-reply.created");
        verify(metrics, never()).failed(any(), any());
    }

    @Test
    void handle_whenReplyEventAndNoStoredPreference_createsNotification() {
        NotificationEvent event = replyEvent();
        when(notificationPreferenceService.shouldNotifyOnReplies(event.recipientUserId(), event.workspaceId()))
                .thenReturn(true);

        handlerWithPreferenceService().handle(event, "message-events", "key");

        verify(createNotificationCommand).execute(any(CreateNotificationInput.class));
        verify(metrics).consumed("message-events", "message-reply.created");
    }

    @Test
    void handle_whenOtherEventType_ignoresReplyPreference() {
        NotificationEvent event = baseEvent("message.mentioned");

        handlerWithPreferenceService().handle(event, "message-events", "key");

        verifyNoInteractions(notificationPreferenceService);
        verify(createNotificationCommand).execute(any(CreateNotificationInput.class));
        verify(metrics).consumed("message-events", "message.mentioned");
    }

    @Test
    void handle_withLegacyConstructorWithoutPreferenceService_processesReplyEvent() {
        NotificationEvent event = replyEvent();

        handler.handle(event, "message-events", "key");

        verifyNoInteractions(notificationPreferenceService);
        verify(createNotificationCommand).execute(any(CreateNotificationInput.class));
        verify(metrics).consumed("message-events", "message-reply.created");
    }

    @Test
    void handle_mapsThreadContextFieldsIntoCreateRequestAndKeepsCompatibility() {
        NotificationEvent event = replyEvent();
        when(notificationPreferenceService.shouldNotifyOnReplies(event.recipientUserId(), event.workspaceId()))
                .thenReturn(true);

        handlerWithPreferenceService().handle(event, "message-events", "key");

        ArgumentCaptor<CreateNotificationInput> captor = ArgumentCaptor.forClass(CreateNotificationInput.class);
        verify(createNotificationCommand).execute(captor.capture());
        CreateNotificationInput input = captor.getValue();
        NotificationCreateRequestDto request = input.request();

        assertThat(input.userId()).isEqualTo(event.recipientUserId());
        assertThat(input.sourceEventId()).isEqualTo(event.eventId());
        assertThat(request.type()).isEqualTo(event.notificationType());
        assertThat(request.title()).isEqualTo(event.title());
        assertThat(request.message()).isEqualTo(event.message());
        assertThat(request.titleKey()).isEqualTo(event.titleKey());
        assertThat(request.titleArgs()).isEqualTo(event.titleArgs());
        assertThat(request.messageKey()).isEqualTo(event.messageKey());
        assertThat(request.messageArgs()).isEqualTo(event.messageArgs());
        assertThat(request.linkType()).isEqualTo(event.linkType());
        assertThat(request.workspaceId()).isEqualTo(event.workspaceId());
        assertThat(request.actorUserId()).isEqualTo(event.actorUserId());
        assertThat(request.conversationId()).isEqualTo(event.conversationId());
        assertThat(request.threadId()).isEqualTo(event.threadId());
        assertThat(request.replyId()).isEqualTo(event.replyId());
        assertThat(request.threadPreview()).isEqualTo(event.threadPreview());
        assertThat(request.replyPreview()).isEqualTo(event.replyPreview());
        assertThat(request.conversationName()).isEqualTo(event.conversationName());

        assertThat(request.linkId()).isEqualTo(event.threadId());
        assertThat(request.message()).isEqualTo(event.replyPreview());
    }

}
