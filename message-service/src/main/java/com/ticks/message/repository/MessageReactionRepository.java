package com.ticks.message.repository;

import com.ticks.message.entity.MessageReactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MessageReactionRepository extends JpaRepository<MessageReactionEntity, UUID> {

    @Query("SELECT r FROM MessageReactionEntity r WHERE r.message.id = :messageId")
    List<MessageReactionEntity> findByMessageId(@Param("messageId") UUID messageId);

    @Query("SELECT r FROM MessageReactionEntity r WHERE r.message.id = :messageId AND r.userId = :userId AND r.emoji = :emoji")
    Optional<MessageReactionEntity> findByMessageIdAndUserIdAndEmoji(@Param("messageId") UUID messageId, @Param("userId") UUID userId, @Param("emoji") String emoji);

    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM MessageReactionEntity r WHERE r.message.id = :messageId AND r.userId = :userId AND r.emoji = :emoji")
    boolean existsByMessageIdAndUserIdAndEmoji(@Param("messageId") UUID messageId, @Param("userId") UUID userId, @Param("emoji") String emoji);

    @Modifying
    @Transactional
    @Query("DELETE FROM MessageReactionEntity r WHERE r.message.id = :messageId AND r.userId = :userId AND r.emoji = :emoji")
    void deleteByMessageIdAndUserIdAndEmoji(@Param("messageId") UUID messageId, @Param("userId") UUID userId, @Param("emoji") String emoji);

    @Query("SELECT r.emoji, COUNT(r) FROM MessageReactionEntity r WHERE r.message.id = :messageId GROUP BY r.emoji")
    List<Object[]> countByMessageIdGroupByEmoji(@Param("messageId") UUID messageId);

    @Query("SELECT r FROM MessageReactionEntity r WHERE r.message.id IN :messageIds")
    List<MessageReactionEntity> findByMessageIdIn(@Param("messageIds") List<UUID> messageIds);

    @Query("SELECT r.message.id, r.emoji, COUNT(r) FROM MessageReactionEntity r WHERE r.message.id IN :messageIds GROUP BY r.message.id, r.emoji")
    List<Object[]> countByMessageIdInGroupByEmoji(@Param("messageIds") List<UUID> messageIds);
}
