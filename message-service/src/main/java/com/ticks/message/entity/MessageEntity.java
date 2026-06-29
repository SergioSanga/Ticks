package com.ticks.message.entity;

import com.ticks.message.constants.MessageTypeEnum;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@SQLDelete(sql = "UPDATE messages SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Table(name = "messages", indexes = {
    @Index(name = "idx_messages_channel", columnList = "channel_id"),
    @Index(name = "idx_messages_user", columnList = "user_id"),
    @Index(name = "idx_messages_parent", columnList = "parent_id"),
    @Index(name = "idx_messages_created_at", columnList = "created_at")
})
public class MessageEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id", nullable = false)
    private ChannelEntity channel;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private MessageEntity parent;

    @OneToMany(mappedBy = "parent")
    private Set<MessageEntity> replies = new HashSet<>();

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 20)
    private MessageTypeEnum messageType = MessageTypeEnum.TEXT;

    @Column(nullable = false)
    private Boolean edited = false;

    @Column(nullable = false)
    private Boolean pinned = false;

    @Column(name = "content_deleted", nullable = false)
    private Boolean contentDeleted = false;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<MessageReactionEntity> reactions = new HashSet<>();

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<MessageFileEntity> files = new HashSet<>();

    public MessageEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public ChannelEntity getChannel() { return channel; }
    public void setChannel(ChannelEntity channel) { this.channel = channel; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public MessageEntity getParent() { return parent; }
    public void setParent(MessageEntity parent) { this.parent = parent; }

    public Set<MessageEntity> getReplies() { return replies; }
    public void setReplies(Set<MessageEntity> replies) { this.replies = replies; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public MessageTypeEnum getMessageType() { return messageType; }
    public void setMessageType(MessageTypeEnum messageType) { this.messageType = messageType; }

    public Boolean getEdited() { return edited; }
    public void setEdited(Boolean edited) { this.edited = edited; }

    public Boolean getPinned() { return pinned; }
    public void setPinned(Boolean pinned) { this.pinned = pinned; }

    public Boolean getContentDeleted() { return contentDeleted; }
    public void setContentDeleted(Boolean contentDeleted) { this.contentDeleted = contentDeleted; }

    public Set<MessageReactionEntity> getReactions() { return reactions; }
    public void setReactions(Set<MessageReactionEntity> reactions) { this.reactions = reactions; }

    public Set<MessageFileEntity> getFiles() { return files; }
    public void setFiles(Set<MessageFileEntity> files) { this.files = files; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MessageEntity message = (MessageEntity) o;
        return id != null && Objects.equals(id, message.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
