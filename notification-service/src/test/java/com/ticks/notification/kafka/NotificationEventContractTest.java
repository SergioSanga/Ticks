package com.ticks.notification.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import com.ticks.notification.kafka.event.NotificationEvent;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationEventContractTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    private NotificationEvent fullReplyEvent() {
        return new NotificationEvent(
                "evt-123",
                "message-reply.created",
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                UUID.fromString("33333333-3333-3333-3333-333333333333"),
                NotificationTypeEnum.MESSAGE,
                "New reply",
                "Reply body",
                LinkTypeEnum.MESSAGE,
                UUID.fromString("44444444-4444-4444-4444-444444444444"),
                UUID.fromString("55555555-5555-5555-5555-555555555555"),
                LocalDateTime.of(2025, 1, 15, 10, 30, 0),
                "corr-abc",
                "notification.reply.title",
                List.of("Alice"),
                "notification.reply.message",
                List.of("Bob"),
                UUID.fromString("66666666-6666-6666-6666-666666666666"),
                UUID.fromString("77777777-7777-7777-7777-777777777777"),
                "Thread preview",
                "Reply preview",
                "General"
        );
    }

    @Test
    void serializedEvent_containsLegacyConsumerFields() throws Exception {
        NotificationEvent event = fullReplyEvent();

        String json = objectMapper.writeValueAsString(event);

        assertThat(json).contains("\"notificationType\":\"MESSAGE\"");
        assertThat(json).contains("\"title\":\"New reply\"");
        assertThat(json).contains("\"message\":\"Reply body\"");
        assertThat(json).contains("\"linkId\":\"44444444-4444-4444-4444-444444444444\"");
        assertThat(json).contains("\"linkType\":\"MESSAGE\"");
        assertThat(json).contains("\"recipientUserId\":\"11111111-1111-1111-1111-111111111111\"");
    }

    @Test
    void roundTrip_preservesAllThreadContextFields() throws Exception {
        NotificationEvent event = fullReplyEvent();

        NotificationEvent deserialized =
                objectMapper.readValue(objectMapper.writeValueAsString(event), NotificationEvent.class);

        assertThat(deserialized).isEqualTo(event);
        assertThat(deserialized.eventId()).isEqualTo("evt-123");
        assertThat(deserialized.eventType()).isEqualTo("message-reply.created");
        assertThat(deserialized.threadId()).isEqualTo(event.threadId());
        assertThat(deserialized.replyId()).isEqualTo(event.replyId());
        assertThat(deserialized.threadPreview()).isEqualTo(event.threadPreview());
        assertThat(deserialized.replyPreview()).isEqualTo(event.replyPreview());
        assertThat(deserialized.conversationName()).isEqualTo(event.conversationName());
        assertThat(deserialized.conversationId()).isEqualTo(event.conversationId());
        assertThat(deserialized.workspaceId()).isEqualTo(event.workspaceId());
        assertThat(deserialized.actorUserId()).isEqualTo(event.actorUserId());
        assertThat(deserialized.linkId()).isEqualTo(event.linkId());
    }

    @Test
    void roundTrip_preservesOccurredAtTimestamp() throws Exception {
        NotificationEvent event = fullReplyEvent();

        NotificationEvent deserialized =
                objectMapper.readValue(objectMapper.writeValueAsString(event), NotificationEvent.class);

        assertThat(deserialized.occurredAt()).isEqualTo(LocalDateTime.of(2025, 1, 15, 10, 30, 0));
    }

    @Test
    void roundTrip_preservesLegacyEventWithoutThreadFields() throws Exception {
        NotificationEvent event = new NotificationEvent(
                "evt-legacy",
                "message.mentioned",
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                UUID.fromString("33333333-3333-3333-3333-333333333333"),
                NotificationTypeEnum.MENTION,
                "You were mentioned",
                "Hello",
                LinkTypeEnum.MESSAGE,
                UUID.fromString("44444444-4444-4444-4444-444444444444"),
                null,
                LocalDateTime.of(2025, 1, 15, 10, 30, 0),
                "corr-1",
                "notification.mention.title",
                null,
                null,
                null
        );

        NotificationEvent deserialized =
                objectMapper.readValue(objectMapper.writeValueAsString(event), NotificationEvent.class);

        assertThat(deserialized).isEqualTo(event);
        assertThat(deserialized.threadId()).isNull();
        assertThat(deserialized.replyId()).isNull();
        assertThat(deserialized.threadPreview()).isNull();
        assertThat(deserialized.replyPreview()).isNull();
        assertThat(deserialized.conversationName()).isNull();
    }
}
