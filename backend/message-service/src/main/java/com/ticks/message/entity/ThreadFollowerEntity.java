package com.ticks.message.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "thread_followers",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_thread_follower", columnNames = {"thread_id", "user_id"})
    },
    indexes = {
        @Index(name = "idx_thread_followers_thread", columnList = "thread_id"),
        @Index(name = "idx_thread_followers_user", columnList = "user_id"),
        @Index(name = "idx_thread_followers_conversation", columnList = "conversation_id")
    }
)
public class ThreadFollowerEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "thread_id", nullable = false)
    private UUID threadId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "following")
    private Boolean following = true;

    public ThreadFollowerEntity() {}

    public ThreadFollowerEntity(UUID threadId, UUID userId, UUID conversationId) {
        this.threadId = threadId;
        this.userId = userId;
        this.conversationId = conversationId;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getThreadId() { return threadId; }
    public void setThreadId(UUID threadId) { this.threadId = threadId; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public UUID getConversationId() { return conversationId; }
    public void setConversationId(UUID conversationId) { this.conversationId = conversationId; }

    public Boolean getFollowing() { return following; }
    public void setFollowing(Boolean following) { this.following = following; }

    public boolean isFollowing() { return !Boolean.FALSE.equals(following); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ThreadFollowerEntity that = (ThreadFollowerEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
