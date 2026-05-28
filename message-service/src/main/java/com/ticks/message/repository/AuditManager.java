package com.ticks.message.repository;

import com.ticks.message.entity.Auditable;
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

        if (Objects.isNull(entity.getIsRemoved())) {
            entity.setIsRemoved(false);
        }

        return entity;
    }
}
