package com.ticks.message.service;

import com.ticks.message.constants.KafkaTopics;
import com.ticks.message.constants.LinkTypeEnum;
import com.ticks.message.constants.NotificationTypeEnum;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.event.NotificationEvent;
import com.ticks.message.i18n.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class MessageEventPublisher {

    private static final Pattern UUID_MENTION = Pattern.compile("@([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})");

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final MessageManager messageManager;

    public MessageEventPublisher(KafkaTemplate<String, Object> kafkaTemplate, MessageManager messageManager) {
        this.kafkaTemplate = kafkaTemplate;
        this.messageManager = messageManager;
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
                        NotificationTypeEnum.MENTION.name(),
                        messageManager.getMessage("notification.mention.title"),
                        trimContent(message.content()),
                        LinkTypeEnum.MESSAGE.name(),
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
                NotificationTypeEnum.DM.name(),
                messageManager.getMessage("notification.directMessage.title"),
                trimContent(message.content()),
                LinkTypeEnum.MESSAGE.name(),
                message.id(),
                LocalDateTime.now(),
                null
        ));
    }

    public void publishThreadReply(MessageResponseDto reply, List<UUID> threadParticipantIds) {
        for (UUID recipientId : threadParticipantIds) {
            if (!recipientId.equals(reply.userId())) {
                publish(new NotificationEvent(
                        UUID.randomUUID().toString(),
                        KafkaTopics.MESSAGE_REPLY_CREATED,
                        recipientId,
                        reply.userId(),
                        reply.workspaceId(),
                        NotificationTypeEnum.MESSAGE.name(),
                        messageManager.getMessage("notification.threadReply.title"),
                        trimContent(reply.content()),
                        LinkTypeEnum.MESSAGE.name(),
                        reply.parentId(),
                        LocalDateTime.now(),
                        null
                ));
            }
        }
    }

    public void publishReactionCreated(UUID recipientUserId, UUID actorUserId, UUID workspaceId, UUID messageId, String emoji) {
        publish(new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.MESSAGE_REACTION_CREATED,
                recipientUserId,
                actorUserId,
                workspaceId,
                NotificationTypeEnum.REACTION.name(),
                messageManager.getMessage("notification.reaction.title"),
                messageManager.getMessage("notification.reaction.message", emoji),
                LinkTypeEnum.MESSAGE.name(),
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
