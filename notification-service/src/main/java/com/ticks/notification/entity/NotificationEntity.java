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

    private NotificationTypeEnum type;

    private String title;

    private String message;

    private LinkTypeEnum linkType;

    private UUID linkId;

    @Indexed
    private Boolean read = false;

    private LocalDateTime readAt;

    public NotificationEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public UUID getWorkspaceId() { return workspaceId; }
    public void setWorkspaceId(UUID workspaceId) { this.workspaceId = workspaceId; }

    public NotificationTypeEnum getType() { return type; }
    public void setType(NotificationTypeEnum type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LinkTypeEnum getLinkType() { return linkType; }
    public void setLinkType(LinkTypeEnum linkType) { this.linkType = linkType; }

    public UUID getLinkId() { return linkId; }
    public void setLinkId(UUID linkId) { this.linkId = linkId; }

    public Boolean getRead() { return read; }
    public void setRead(Boolean read) { this.read = read; }

    public LocalDateTime getReadAt() { return readAt; }
    public void setReadAt(LocalDateTime readAt) { this.readAt = readAt; }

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
