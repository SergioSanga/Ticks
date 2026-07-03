package com.ticks.message.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ticks.message.entity.DmMessageEntity;

public interface DmMessageRepository extends JpaRepository<DmMessageEntity, UUID>{

	List<DmMessageEntity> findByDirectMessage_IdOrderByCreatedAtAsc(UUID dmId);

	Optional<DmMessageEntity> findByIdAndDirectMessage_Id(UUID id, UUID dmId);
}
