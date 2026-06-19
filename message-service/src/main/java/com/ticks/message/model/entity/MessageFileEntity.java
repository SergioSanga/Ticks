package com.ticks.message.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "message_files", indexes = {
    @Index(name = "idx_message_files_message", columnList = "message_id"),
    @Index(name = "idx_message_files_file", columnList = "file_item_id")
})
public class MessageFileEntity extends Audit implements Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    private MessageEntity message;

    @Column(name = "file_item_id", nullable = false)
    private UUID fileItemId;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex = 0;

    public MessageFileEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public MessageEntity getMessage() { return message; }
    public void setMessage(MessageEntity message) { this.message = message; }

    public UUID getFileItemId() { return fileItemId; }
    public void setFileItemId(UUID fileItemId) { this.fileItemId = fileItemId; }

    public Integer getOrderIndex() { return orderIndex; }
    public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MessageFileEntity that = (MessageFileEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
