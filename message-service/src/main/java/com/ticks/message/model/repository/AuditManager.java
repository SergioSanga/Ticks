package com.ticks.message.model.repository;

import com.ticks.message.model.entity.Auditable;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Objects;

@Component
public class AuditManager {

    public <T extends Auditable> T audit(T entity) {
        LocalDateTime now = LocalDateTime.now();

        if (Objects.isNull(entity.getCreatedAt())) {
            entity.setCreatedAt(now);
        }

        entity.setUpdatedAt(now);

        if (Objects.isNull(entity.getDeleted())) {
            entity.setDeleted(false);
        }

        return entity;
    }
}
