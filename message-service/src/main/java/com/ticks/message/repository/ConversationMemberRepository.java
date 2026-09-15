package com.ticks.message.repository;

import com.ticks.message.entity.ConversationMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationMemberRepository extends JpaRepository<ConversationMemberEntity, UUID> {

    Optional<ConversationMemberEntity> findByConversation_IdAndUserId(UUID conversationId, UUID userId);

    boolean existsByConversation_IdAndUserId(UUID conversationId, UUID userId);

    List<ConversationMemberEntity> findByConversation_Id(UUID conversationId);
}
