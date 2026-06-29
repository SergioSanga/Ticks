package com.ticks.notification.entity;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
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

    private NotificationTypeEnum type;

    private String title;

    private String message;

    private LinkTypeEnum linkType;

    private UUID linkId;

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
        this(id, userId, workspaceId, null, type, title, message, linkType, linkId);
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
        this.id = id;
        this.userId = userId;
        this.workspaceId = workspaceId;
        this.sourceEventId = sourceEventId;
        this.type = type;
        this.title = title;
        this.message = message;
        this.linkType = linkType;
        this.linkId = linkId;
        this.read = false;
    }

    public UUID getId() { return id; }

    public UUID getUserId() { return userId; }

    public UUID getWorkspaceId() { return workspaceId; }

    public String getSourceEventId() { return sourceEventId; }

    public NotificationTypeEnum getType() { return type; }

    public String getTitle() { return title; }

    public String getMessage() { return message; }

    public LinkTypeEnum getLinkType() { return linkType; }

    public UUID getLinkId() { return linkId; }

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
