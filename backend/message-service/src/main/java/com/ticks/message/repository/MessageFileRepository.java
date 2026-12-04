package com.ticks.message.repository;

import com.ticks.message.entity.MessageFileEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MessageFileRepository extends JpaRepository<MessageFileEntity, UUID> {

	List<MessageFileEntity> findByMessage_Conversation_IdAndMessage_ContentDeletedFalseAndDeletedFalseOrderByCreatedAtDesc(
		UUID conversationId, Pageable pageable);

	List<MessageFileEntity> findByFileItemIdAndDeletedFalse(UUID fileItemId);
}
