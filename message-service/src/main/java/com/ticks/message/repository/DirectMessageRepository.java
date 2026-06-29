package com.ticks.message.repository;

import com.ticks.message.entity.DirectMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DirectMessageRepository extends JpaRepository<DirectMessageEntity, UUID> {

	Optional<DirectMessageEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

	@Query("""
		SELECT dm FROM DirectMessageEntity dm
		WHERE dm.workspaceId = :workspaceId
			AND (
				(dm.user1Id = :userA AND dm.user2Id = :userB)
				OR
				(dm.user1Id = :userB AND dm.user2Id = :userA)
			)
		""")
	Optional<DirectMessageEntity> findConversation(
		@Param("workspaceId") UUID workspaceId,
		@Param("userA") UUID userA,
		@Param("userB") UUID userB
	);

	@Query("""
		SELECT dm FROM DirectMessageEntity dm
		WHERE dm.workspaceId = :workspaceId
			AND (dm.user1Id = :userId OR dm.user2Id = :userId)
		ORDER BY dm.updatedAt DESC
		""")
	List<DirectMessageEntity> findAllByWorkspaceAndUser(
		@Param("workspaceId") UUID workspaceId,
		@Param("userId") UUID userId
	);
}
