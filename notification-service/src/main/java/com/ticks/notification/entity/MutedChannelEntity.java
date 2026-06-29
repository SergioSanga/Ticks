package com.ticks.notification.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Document(collection = "muted_channels")
public class MutedChannelEntity extends Audit {

    @Id
    private UUID id;

    @Indexed
    private UUID userId;

    @Indexed
    private UUID channelId;

    private LocalDateTime mutedUntil;

    protected MutedChannelEntity() {}

    public MutedChannelEntity(UUID id, UUID userId, UUID channelId, LocalDateTime mutedUntil) {
        this.id = id;
        this.userId = userId;
        this.channelId = channelId;
        this.mutedUntil = mutedUntil;
    }

    public UUID getId() { return id; }

    public UUID getUserId() { return userId; }

    public UUID getChannelId() { return channelId; }

    public LocalDateTime getMutedUntil() { return mutedUntil; }
    public void setMutedUntil(LocalDateTime mutedUntil) { this.mutedUntil = mutedUntil; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MutedChannelEntity that = (MutedChannelEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
