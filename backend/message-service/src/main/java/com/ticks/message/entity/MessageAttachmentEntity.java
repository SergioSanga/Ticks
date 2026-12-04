package com.ticks.message.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.util.Objects;
import java.util.UUID;

@MappedSuperclass
public abstract class MessageAttachmentEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "file_item_id", nullable = false)
    private UUID fileItemId;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex = 0;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "mime_type", length = 100)
    private String mimeType;

    @Column(name = "file_size")
    private Long fileSize;

    protected MessageAttachmentEntity() {}

    protected MessageAttachmentEntity(UUID fileItemId, Integer orderIndex, String fileName, String mimeType, Long fileSize) {
        this.fileItemId = fileItemId;
        this.orderIndex = orderIndex;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.fileSize = fileSize;
    }

    public UUID getId() { return id; }

    public UUID getFileItemId() { return fileItemId; }

    public Integer getOrderIndex() { return orderIndex; }

    public String getFileName() { return fileName; }

    public String getMimeType() { return mimeType; }

    public Long getFileSize() { return fileSize; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MessageAttachmentEntity that = (MessageAttachmentEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
