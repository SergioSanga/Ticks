package com.ticks.message.service;

import com.ticks.message.constants.KafkaTopics;
import com.ticks.message.constants.LinkTypeEnum;
import com.ticks.message.constants.NotificationTypeEnum;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.ThreadNotificationContext;
import com.ticks.message.event.NotificationEvent;
import com.ticks.message.gateway.authservice.AuthServiceClient;
import com.ticks.message.gateway.authservice.dto.response.UserResponse;
import com.ticks.message.i18n.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class MessageEventPublisher {

    private static final Pattern USERNAME_MENTION = Pattern.compile("@([a-zA-Z0-9_-]+)");

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final MessageManager messageManager;
    private final AuthServiceClient authServiceClient;

    public MessageEventPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                                  MessageManager messageManager,
                                  AuthServiceClient authServiceClient) {
        this.kafkaTemplate = kafkaTemplate;
        this.messageManager = messageManager;
        this.authServiceClient = authServiceClient;
    }

    public void publishMentions(MessageResponseDto message, String content) {
        Set<String> usernames = extractMentionedUsernames(content);
        if (usernames.isEmpty()) {
            return;
        }

        Map<String, UUID> resolvedUsers = resolveUsernames(usernames);

        for (Map.Entry<String, UUID> entry : resolvedUsers.entrySet()) {
            UUID recipientId = entry.getValue();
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
                        message.conversationId(),
                        LocalDateTime.now(),
                        null,
                        "notification.mention.title",
                        null,
                        null,
                        null
                ));
            }
        }
    }

    public void publishDirectMessageCreated(MessageResponseDto message, UUID recipientId) {
        publish(new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.DIRECT_MESSAGE_CREATED,
                recipientId,
                message.userId(),
                message.workspaceId(),
                NotificationTypeEnum.DM.name(),
                messageManager.getMessage("notification.directMessage.title"),
                trimContent(message.content()),
                LinkTypeEnum.MESSAGE.name(),
                message.id(),
                message.conversationId(),
                LocalDateTime.now(),
                null,
                "notification.directMessage.title",
                null,
                null,
                null
        ));
    }

    public void publishThreadReply(
            MessageResponseDto reply,
            ThreadNotificationContext context,
            List<UUID> followerIds) {
        String threadPreview = preview(context.thread());
        String replyPreview = preview(reply);
        for (UUID recipientId : followerIds) {
            publish(new NotificationEvent(
                        UUID.randomUUID().toString(),
                        KafkaTopics.MESSAGE_REPLY_CREATED,
                        recipientId,
                        reply.userId(),
                        reply.workspaceId(),
                        NotificationTypeEnum.MESSAGE.name(),
                        messageManager.getMessage("notification.threadReply.title"),
                        replyPreview,
                        LinkTypeEnum.MESSAGE.name(),
                        reply.parentId(),
                        reply.conversationId(),
                        LocalDateTime.now(),
                        null,
                        "notification.threadReply.title",
                        null,
                        null,
                        null,
                        context.thread().id(),
                        reply.id(),
                        threadPreview,
                        replyPreview,
                        context.conversationName()
            ));
        }
    }

    public void publishMessagePinned(MessageResponseDto message, UUID actorId, List<UUID> recipients) {
        for (UUID recipientId : recipients) {
            publish(new NotificationEvent(
                UUID.randomUUID().toString(), KafkaTopics.MESSAGE_PINNED, recipientId, actorId,
                message.workspaceId(), NotificationTypeEnum.MESSAGE.name(),
                messageManager.getMessage("notification.messagePinned.title"), preview(message),
                LinkTypeEnum.MESSAGE.name(), message.id(), message.conversationId(), LocalDateTime.now(),
                null, "notification.messagePinned.title", null, null, null,
                message.parentId() != null ? message.parentId() : message.id(),
                message.parentId() != null ? message.id() : null,
                null, null, null));
        }
    }

    private void publish(NotificationEvent event) {
        kafkaTemplate.send(KafkaTopics.MESSAGE_EVENTS, event.recipientUserId().toString(), event);
        log.info("Published message notification event eventId={} eventType={} key={}",
                event.eventId(), event.eventType(), event.recipientUserId());
    }

    private Set<String> extractMentionedUsernames(String content) {
        Set<String> usernames = new HashSet<>();
        if (content == null || content.isBlank()) {
            return usernames;
        }
        Matcher matcher = USERNAME_MENTION.matcher(content);
        while (matcher.find()) {
            usernames.add(matcher.group(1));
        }
        return usernames;
    }

    private Map<String, UUID> resolveUsernames(Set<String> usernames) {
        if (usernames.isEmpty()) {
            return Map.of();
        }
        try {
            List<UserResponse> users = authServiceClient.getUsersByUsernames(List.copyOf(usernames));
            return users.stream()
                    .collect(Collectors.toMap(UserResponse::username, UserResponse::id));
        } catch (Exception e) {
            log.warn("Failed to resolve usernames for mentions: {}", e.getMessage());
            return Map.of();
        }
    }

    private String trimContent(String content) {
        if (content == null || content.length() <= 240) {
            return content;
        }
        return content.substring(0, 237) + "...";
    }

    private String preview(MessageResponseDto message) {
        if (message.content() != null && !message.content().isBlank()) {
            return trimContent(message.content());
        }
        if (message.files() != null && !message.files().isEmpty()) {
            return trimContent("[Attachment: " + message.files().getFirst().fileName() + "]");
        }
        return "[Attachment]";
    }
}
