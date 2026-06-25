package com.ticks.message.entity;

import com.ticks.message.constants.MessageTypeEnum;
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
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.Objects;
import java.util.UUID;

@Entity
@SQLDelete(sql = "UPDATE dm_messages SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Table(name = "dm_messages", indexes = {
    @Index(name = "idx_dm_messages_dm", columnList = "dm_id"),
    @Index(name = "idx_dm_messages_sender", columnList = "sender_id"),
    @Index(name = "idx_dm_messages_created_at", columnList = "created_at")
})
public class DmMessageEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dm_id", nullable = false)
    private DirectMessageEntity directMessage;

    @Column(name = "sender_id", nullable = false)
    private UUID senderId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 20)
    private MessageTypeEnum messageType = MessageTypeEnum.TEXT;

    @Column(nullable = false)
    private Boolean edited = false;

    public DmMessageEntity() {}

    public UUID getId() { return id; }

    public DirectMessageEntity getDirectMessage() { return directMessage; }
    public void setDirectMessage(DirectMessageEntity directMessage) { this.directMessage = directMessage; }

    public UUID getSenderId() { return senderId; }
    public void setSenderId(UUID senderId) { this.senderId = senderId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public MessageTypeEnum getMessageType() { return messageType; }
    public void setMessageType(MessageTypeEnum messageType) { this.messageType = messageType; }

    public Boolean getEdited() { return edited; }
    public void setEdited(Boolean edited) { this.edited = edited; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DmMessageEntity that = (DmMessageEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
