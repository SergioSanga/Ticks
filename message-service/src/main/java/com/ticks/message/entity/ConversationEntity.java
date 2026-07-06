package com.ticks.message.entity;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.ConversationTypeEnum;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@SQLDelete(sql = "UPDATE conversations SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Table(name = "conversations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_conversation_direct_pair", columnNames = {"workspace_id", "type", "direct_key"})
    },
    indexes = {
        @Index(name = "idx_conversations_workspace", columnList = "workspace_id"),
        @Index(name = "idx_conversations_workspace_type", columnList = "workspace_id,type"),
        @Index(name = "idx_conversations_name", columnList = "name")
    }
)
public class ConversationEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConversationTypeEnum type;

    @Column(length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ChannelVisibilityEnum visibility;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "direct_key", length = 80)
    private String directKey;

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<ConversationMemberEntity> members = new HashSet<>();

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<MessageEntity> messages = new HashSet<>();

    public ConversationEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getWorkspaceId() { return workspaceId; }
    public void setWorkspaceId(UUID workspaceId) { this.workspaceId = workspaceId; }

    public ConversationTypeEnum getType() { return type; }
    public void setType(ConversationTypeEnum type) { this.type = type; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public ChannelVisibilityEnum getVisibility() { return visibility; }
    public void setVisibility(ChannelVisibilityEnum visibility) { this.visibility = visibility; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public String getDirectKey() { return directKey; }
    public void setDirectKey(String directKey) { this.directKey = directKey; }

    public Set<ConversationMemberEntity> getMembers() { return members; }
    public void setMembers(Set<ConversationMemberEntity> members) { this.members = members; }

    public Set<MessageEntity> getMessages() { return messages; }
    public void setMessages(Set<MessageEntity> messages) { this.messages = messages; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ConversationEntity that = (ConversationEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
