package com.ticks.message.model.entity;

import java.time.LocalDateTime;

public interface Auditable {

    LocalDateTime getCreatedAt();

    void setCreatedAt(LocalDateTime createdAt);

    LocalDateTime getUpdatedAt();

    void setUpdatedAt(LocalDateTime updatedAt);

    Boolean getDeleted();

    void setDeleted(Boolean deleted);

    LocalDateTime getDeletedAt();

    void setDeletedAt(LocalDateTime deletedAt);
}
