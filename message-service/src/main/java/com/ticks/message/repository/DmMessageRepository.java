package com.ticks.message.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ticks.message.entity.DmMessageEntity;

public interface DmMessageRepository extends JpaRepository<DmMessageEntity, UUID>{

	List<DmMessageEntity> findByDirectMessage_IdAndDeletedFalseOrderByCreatedAtAsc(UUID dmId);
}
