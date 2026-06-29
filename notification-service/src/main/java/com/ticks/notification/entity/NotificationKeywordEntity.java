package com.ticks.notification.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Objects;
import java.util.UUID;

@Document(collection = "notification_keywords")
public class NotificationKeywordEntity extends Audit {

    @Id
    private UUID id;

    @Indexed
    private UUID userId;

    @Indexed
    private UUID workspaceId;

    private String keyword;

    private Boolean caseSensitive = false;

    private Boolean active = true;

    protected NotificationKeywordEntity() {}

    public NotificationKeywordEntity(
            UUID id,
            UUID userId,
            UUID workspaceId,
            String keyword,
            Boolean caseSensitive
    ) {
        this.id = id;
        this.userId = userId;
        this.workspaceId = workspaceId;
        this.keyword = keyword;
        this.caseSensitive = caseSensitive;
        this.active = true;
    }

    public UUID getId() { return id; }

    public UUID getUserId() { return userId; }

    public UUID getWorkspaceId() { return workspaceId; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public Boolean getCaseSensitive() { return caseSensitive; }
    public void setCaseSensitive(Boolean caseSensitive) { this.caseSensitive = caseSensitive; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotificationKeywordEntity that = (NotificationKeywordEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
