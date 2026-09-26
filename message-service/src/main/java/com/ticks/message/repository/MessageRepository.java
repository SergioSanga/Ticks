package com.ticks.message.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ticks.message.entity.MessageEntity;

public interface MessageRepository extends JpaRepository<MessageEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MessageEntity m WHERE m.id = :messageId")
    Optional<MessageEntity> findForPinUpdate(@Param("messageId") UUID messageId);

    Page<MessageEntity> findByConversation_IdAndPinnedTrueAndContentDeletedFalse(
        UUID conversationId, Pageable pageable);

    long countByParent_Id(UUID parentId);

	List<MessageEntity> findByConversation_IdOrderByCreatedAtDesc(UUID conversationId, Pageable pageable);

	Optional<MessageEntity> findByIdAndConversation_Id(UUID id, UUID conversationId);

	List<MessageEntity> findByConversation_IdAndCreatedAtBeforeOrderByCreatedAtDesc(
		UUID conversationId, LocalDateTime before, Pageable pageable);

	List<MessageEntity> findByParent_IdOrderByCreatedAtAsc(UUID parentId);

	List<MessageEntity> findByParent_IdIn(List<UUID> parentIds);

	List<MessageEntity> findByIdOrParent_Id(UUID id, UUID parentId);

	@Query("""
		SELECT m FROM MessageEntity m
		WHERE m.conversation.id = :conversationId
			AND LOWER(m.content) LIKE LOWER(CONCAT('%', :query, '%')) ESCAPE '\\'
			AND m.createdAt >= :from
			AND m.createdAt <= :to
		ORDER BY
			CASE WHEN LOWER(m.content) = LOWER(:query) THEN 0
				WHEN LOWER(m.content) LIKE LOWER(CONCAT(:query, '%')) THEN 1
				ELSE 2 END ASC,
		  	m.createdAt DESC
	""")
	Page<MessageEntity> searchByContent(
		@Param("conversationId") UUID conversationId,
		@Param("query") String query,
		@Param("from") LocalDateTime from,
		@Param("to") LocalDateTime to,
		Pageable pageable);

	@Query("""
		SELECT m FROM MessageEntity m
		WHERE m.conversation.id = :conversationId
			AND LOWER(m.content) LIKE LOWER(CONCAT('%', :query, '%')) ESCAPE '\\'
			AND m.createdAt >= :from
			AND m.createdAt <= :to
			AND m.userId = :authorId
		ORDER BY
			CASE WHEN LOWER(m.content) = LOWER(:query) THEN 0
				WHEN LOWER(m.content) LIKE LOWER(CONCAT(:query, '%')) THEN 1
				ELSE 2 END ASC,
		 	m.createdAt DESC
	""")
	Page<MessageEntity> searchByContentAndAuthor(
		@Param("conversationId") UUID conversationId,
		@Param("query") String query,
		@Param("from") LocalDateTime from,
		@Param("to") LocalDateTime to,
		@Param("authorId") UUID authorId,
		Pageable pageable);

	@Query("""
		SELECT m FROM MessageEntity m
		JOIN m.conversation c
		JOIN c.members cm
		WHERE c.workspaceId = :workspaceId
			AND cm.userId = :userId
			AND (:channelId IS NULL OR m.conversation.id = :channelId)
			AND LOWER(m.content) LIKE LOWER(CONCAT('%', :query, '%')) ESCAPE '\\'
			AND m.createdAt >= :from
			AND m.createdAt < :to
		ORDER BY
			CASE WHEN LOWER(m.content) = LOWER(:query) THEN 0
				WHEN LOWER(m.content) LIKE LOWER(CONCAT(:query, '%')) THEN 1
				ELSE 2 END ASC,
			m.createdAt DESC
	""")
	Page<MessageEntity> searchByContentInWorkspace(
		@Param("workspaceId") UUID workspaceId,
		@Param("userId") UUID userId,
		@Param("channelId") UUID channelId,
		@Param("query") String query,
		@Param("from") LocalDateTime from,
		@Param("to") LocalDateTime to,
		Pageable pageable);

	@Query("""
		SELECT m FROM MessageEntity m
		JOIN m.conversation c
		JOIN c.members cm
		WHERE c.workspaceId = :workspaceId
			AND cm.userId = :userId
			AND (:channelId IS NULL OR m.conversation.id = :channelId)
			AND LOWER(m.content) LIKE LOWER(CONCAT('%', :query, '%')) ESCAPE '\\'
			AND m.createdAt >= :from
			AND m.createdAt < :to
			AND m.userId = :authorId
		ORDER BY
			CASE WHEN LOWER(m.content) = LOWER(:query) THEN 0
				WHEN LOWER(m.content) LIKE LOWER(CONCAT(:query, '%')) THEN 1
				ELSE 2 END ASC,
			m.createdAt DESC
	""")
	Page<MessageEntity> searchByContentAndAuthorInWorkspace(
		@Param("workspaceId") UUID workspaceId,
		@Param("userId") UUID userId,
		@Param("channelId") UUID channelId,
		@Param("query") String query,
		@Param("from") LocalDateTime from,
		@Param("to") LocalDateTime to,
		@Param("authorId") UUID authorId,
		Pageable pageable);

	@Query("""
		SELECT DISTINCT m FROM MessageEntity m
		JOIN m.conversation c
		JOIN c.members cm
		WHERE m.id IN :ids
			AND c.workspaceId = :workspaceId
			AND cm.userId = :userId
		""")
	List<MessageEntity> findForAiResults(
		@Param("ids") List<UUID> ids,
		@Param("workspaceId") UUID workspaceId,
		@Param("userId") UUID userId);

	@Query("""
		SELECT COUNT(m) FROM MessageEntity m
		WHERE m.conversation.id = :conversationId
			AND m.userId <> :userId
			AND m.createdAt > :since
			AND m.contentDeleted = false
		""")
	long countUnread(
		@Param("conversationId") UUID conversationId,
		@Param("userId") UUID userId,
		@Param("since") LocalDateTime since);

	@Query("""
		SELECT m.conversation.id AS conversationId, COUNT(m) AS unreadCount
		FROM MessageEntity m, ConversationMemberEntity cm
		WHERE cm.conversation.id = m.conversation.id
			AND cm.userId = :userId
			AND m.conversation.workspaceId = :workspaceId
			AND m.userId <> :userId
			AND m.contentDeleted = false
			AND m.createdAt > COALESCE(cm.lastReadAt, cm.joinedAt)
		GROUP BY m.conversation.id
		""")
	List<ConversationUnreadCountView> countUnreadByConversation(
		@Param("workspaceId") UUID workspaceId,
		@Param("userId") UUID userId);

	@Query("""
		SELECT m FROM MessageEntity m
		WHERE m.conversation.id = :conversationId
			AND m.userId <> :userId
			AND m.createdAt > :since
			AND m.contentDeleted = false
		ORDER BY m.createdAt ASC
		""")
	List<MessageEntity> findUnread(
		@Param("conversationId") UUID conversationId,
		@Param("userId") UUID userId,
		@Param("since") LocalDateTime since,
		Pageable pageable);

	@Query("""
		SELECT m FROM MessageEntity m
		WHERE m.conversation.id = :conversationId
			AND m.userId <> :userId
			AND m.createdAt > :since
			AND m.contentDeleted = false
		ORDER BY m.createdAt DESC
		""")
	List<MessageEntity> findUnreadLatest(
		@Param("conversationId") UUID conversationId,
		@Param("userId") UUID userId,
		@Param("since") LocalDateTime since,
		Pageable pageable);
}
