package com.ticks.message.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record DirectMessageResponseDto(
	UUID id,
	UUID workspaceId,
	UUID user1Id,
	UUID user2Id,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

}
