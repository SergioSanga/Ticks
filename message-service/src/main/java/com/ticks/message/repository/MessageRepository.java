package com.ticks.message.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ticks.message.entity.MessageEntity;

public interface MessageRepository extends JpaRepository<MessageEntity, UUID> {

	List<MessageEntity> findByChannel_IdAndDeletedFalseOrderByCreatedAtAsc(UUID channelId);
}
