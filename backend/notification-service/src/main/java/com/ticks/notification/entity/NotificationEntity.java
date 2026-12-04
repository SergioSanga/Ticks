package com.ticks.notification.entity;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Document(collection = "notifications")
public class NotificationEntity extends Audit {

    @Id
    private UUID id;

    @Indexed
    private UUID userId;

    @Indexed
    private UUID workspaceId;

    @Indexed(unique = true, sparse = true)
    private String sourceEventId;

    private UUID actorUserId;

    private NotificationTypeEnum type;

    private String title;

    private String message;

    private String titleKey;

    private List<String> titleArgs;

    private String messageKey;

    private List<String> messageArgs;

    private LinkTypeEnum linkType;

    private UUID linkId;

    private UUID conversationId;

    private UUID threadId;
    private UUID replyId;
    private String threadPreview;
    private String replyPreview;
    private String conversationName;

    @Indexed
    private Boolean read = false;

    private LocalDateTime readAt;

    protected NotificationEntity() {}

    public NotificationEntity(
            UUID id,
            UUID userId,
            UUID workspaceId,
            NotificationTypeEnum type,
            String title,
            String message,
            LinkTypeEnum linkType,
            UUID linkId
    ) {
        this(id, userId, workspaceId, null, type, title, message, linkType, linkId,
            null, null, null, null, null, null, null, null, null, null, null);
    }

    public NotificationEntity(
            UUID id,
            UUID userId,
            UUID workspaceId,
            String sourceEventId,
            NotificationTypeEnum type,
            String title,
            String message,
            LinkTypeEnum linkType,
            UUID linkId
    ) {
        this(id, userId, workspaceId, sourceEventId, type, title, message, linkType, linkId,
            null, null, null, null, null, null, null, null, null, null, null);
    }

    public NotificationEntity(
            UUID id,
            UUID userId,
            UUID workspaceId,
            String sourceEventId,
            NotificationTypeEnum type,
            String title,
            String message,
            LinkTypeEnum linkType,
            UUID linkId,
            UUID actorUserId
    ) {
        this(id, userId, workspaceId, sourceEventId, type, title, message, linkType, linkId,
            actorUserId, null, null, null, null, null, null, null, null, null, null);
    }

    public NotificationEntity(
            UUID id,
            UUID userId,
            UUID workspaceId,
            String sourceEventId,
            NotificationTypeEnum type,
            String title,
            String message,
            LinkTypeEnum linkType,
            UUID linkId,
            UUID actorUserId,
            UUID conversationId,
            String titleKey,
            List<String> titleArgs,
            String messageKey,
            List<String> messageArgs,
            UUID threadId,
            UUID replyId,
            String threadPreview,
            String replyPreview,
            String conversationName
    ) {
        this.id = id;
        this.userId = userId;
        this.workspaceId = workspaceId;
        this.sourceEventId = sourceEventId;
        this.actorUserId = actorUserId;
        this.type = type;
        this.title = title;
        this.message = message;
        this.titleKey = titleKey;
        this.titleArgs = titleArgs;
        this.messageKey = messageKey;
        this.messageArgs = messageArgs;
        this.linkType = linkType;
        this.linkId = linkId;
        this.conversationId = conversationId;
        this.threadId = threadId;
        this.replyId = replyId;
        this.threadPreview = threadPreview;
        this.replyPreview = replyPreview;
        this.conversationName = conversationName;
        this.read = false;
    }

    public NotificationEntity(
            UUID id, UUID userId, UUID workspaceId, String sourceEventId,
            NotificationTypeEnum type, String title, String message, LinkTypeEnum linkType,
            UUID linkId, UUID actorUserId, UUID conversationId, String titleKey,
            List<String> titleArgs, String messageKey, List<String> messageArgs
    ) {
        this(id, userId, workspaceId, sourceEventId, type, title, message, linkType, linkId,
            actorUserId, conversationId, titleKey, titleArgs, messageKey, messageArgs,
            null, null, null, null, null);
    }

    public UUID getId() { return id; }

    public UUID getUserId() { return userId; }

    public UUID getWorkspaceId() { return workspaceId; }

    public String getSourceEventId() { return sourceEventId; }

    public UUID getActorUserId() { return actorUserId; }

    public NotificationTypeEnum getType() { return type; }

    public String getTitle() { return title; }

    public String getMessage() { return message; }

    public String getTitleKey() { return titleKey; }

    public List<String> getTitleArgs() { return titleArgs; }

    public String getMessageKey() { return messageKey; }

    public List<String> getMessageArgs() { return messageArgs; }

    public LinkTypeEnum getLinkType() { return linkType; }

    public UUID getLinkId() { return linkId; }

    public UUID getConversationId() { return conversationId; }

    public UUID getThreadId() { return threadId; }
    public UUID getReplyId() { return replyId; }
    public String getThreadPreview() { return threadPreview; }
    public String getReplyPreview() { return replyPreview; }
    public String getConversationName() { return conversationName; }

    public Boolean getRead() { return read; }

    public LocalDateTime getReadAt() { return readAt; }

    public void markAsRead(LocalDateTime readAt) {
        this.read = true;
        this.readAt = readAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotificationEntity that = (NotificationEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }


}
