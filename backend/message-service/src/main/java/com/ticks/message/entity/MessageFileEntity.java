package com.ticks.message.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "message_files", indexes = {
    @Index(name = "idx_message_files_message", columnList = "message_id"),
    @Index(name = "idx_message_files_file", columnList = "file_item_id")
})
public class MessageFileEntity extends MessageAttachmentEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    private MessageEntity message;

    public MessageFileEntity() {}

    public MessageFileEntity(MessageEntity message, UUID fileItemId, Integer orderIndex,
                              String fileName, String mimeType, Long fileSize) {
        super(fileItemId, orderIndex, fileName, mimeType, fileSize);
        this.message = message;
    }

    public MessageEntity getMessage() { return message; }
}
