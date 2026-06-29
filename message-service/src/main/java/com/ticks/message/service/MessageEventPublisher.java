package com.ticks.message.service;

import com.ticks.message.constants.KafkaTopics;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.event.NotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class MessageEventPublisher {

    private static final Pattern UUID_MENTION = Pattern.compile("@([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})");

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public MessageEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishMentions(MessageResponseDto message, String content) {
        for (UUID recipientId : extractMentionedUsers(content)) {
            if (!recipientId.equals(message.userId())) {
                publish(new NotificationEvent(
                        UUID.randomUUID().toString(),
                        KafkaTopics.MESSAGE_MENTIONED,
                        recipientId,
                        message.userId(),
                        message.workspaceId(),
                        "MENTION",
                        "You were mentioned",
                        trimContent(message.content()),
                        "MESSAGE",
                        message.id(),
                        LocalDateTime.now(),
                        null
                ));
            }
        }
    }

    public void publishDirectMessageCreated(DmMessageResponseDto message) {
        publish(new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.DIRECT_MESSAGE_CREATED,
                message.recipientId(),
                message.senderId(),
                message.workspaceId(),
                "DM",
                "New direct message",
                trimContent(message.content()),
                "MESSAGE",
                message.id(),
                LocalDateTime.now(),
                null
        ));
    }

    public void publishReactionCreated(UUID recipientUserId, UUID actorUserId, UUID workspaceId, UUID messageId, String emoji) {
        publish(new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.MESSAGE_REACTION_CREATED,
                recipientUserId,
                actorUserId,
                workspaceId,
                "REACTION",
                "New reaction",
                "Reacted with " + emoji,
                "MESSAGE",
                messageId,
                LocalDateTime.now(),
                null
        ));
    }

    private void publish(NotificationEvent event) {
        kafkaTemplate.send(KafkaTopics.MESSAGE_EVENTS, event.recipientUserId().toString(), event);
        log.info("Published message notification event eventId={} eventType={} key={}",
                event.eventId(), event.eventType(), event.recipientUserId());
    }

    private Set<UUID> extractMentionedUsers(String content) {
        Set<UUID> userIds = new HashSet<>();
        if (content == null || content.isBlank()) {
            return userIds;
        }
        Matcher matcher = UUID_MENTION.matcher(content);
        while (matcher.find()) {
            userIds.add(UUID.fromString(matcher.group(1)));
        }
        return userIds;
    }

    private String trimContent(String content) {
        if (content == null || content.length() <= 240) {
            return content;
        }
        return content.substring(0, 237) + "...";
    }
}
