package com.ticks.message.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@SQLDelete(sql = "UPDATE direct_messages SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Table(name = "direct_messages",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_dm_users_workspace", columnNames = {"workspace_id", "user1_id", "user2_id"})
    },
    indexes = {
        @Index(name = "idx_dm_workspace", columnList = "workspace_id"),
        @Index(name = "idx_dm_user1", columnList = "user1_id"),
        @Index(name = "idx_dm_user2", columnList = "user2_id")
    }
)
public class DirectMessageEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(name = "user1_id", nullable = false)
    private UUID user1Id;

    @Column(name = "user2_id", nullable = false)
    private UUID user2Id;

    @OneToMany(mappedBy = "directMessage", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<DmMessageEntity> messages = new HashSet<>();

    public DirectMessageEntity() {}

    public UUID getId() { return id; }

    public UUID getWorkspaceId() { return workspaceId; }
    public void setWorkspaceId(UUID workspaceId) { this.workspaceId = workspaceId; }

    public UUID getUser1Id() { return user1Id; }
    public void setUser1Id(UUID user1Id) { this.user1Id = user1Id; }

    public UUID getUser2Id() { return user2Id; }
    public void setUser2Id(UUID user2Id) { this.user2Id = user2Id; }

    public Set<DmMessageEntity> getMessages() { return messages; }
    public void setMessages(Set<DmMessageEntity> messages) { this.messages = messages; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DirectMessageEntity that = (DirectMessageEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
