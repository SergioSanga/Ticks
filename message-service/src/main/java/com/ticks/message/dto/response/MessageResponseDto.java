package com.ticks.message.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import com.ticks.message.constants.MessageTypeEnum;

public record MessageResponseDto(
	UUID id,
	UUID channelId,
	UUID workspaceId,
	UUID userId,
	UUID parentId,
	String content,
	MessageTypeEnum messageType,
	Boolean edited,
	Boolean pinned,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

}
