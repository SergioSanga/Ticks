package com.ticks.notification.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Objects;
import java.util.UUID;

@Document(collection = "muted_threads")
public class MutedThreadEntity extends Audit {

    @Id
    private UUID id;

    @Indexed
    private UUID userId;

    @Indexed
    private UUID messageId;

    protected MutedThreadEntity() {}

    public MutedThreadEntity(UUID id, UUID userId, UUID messageId) {
        this.id = id;
        this.userId = userId;
        this.messageId = messageId;
    }

    public UUID getId() { return id; }

    public UUID getUserId() { return userId; }

    public UUID getMessageId() { return messageId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MutedThreadEntity that = (MutedThreadEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
