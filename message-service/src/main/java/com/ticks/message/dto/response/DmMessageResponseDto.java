package com.ticks.message.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import com.ticks.message.constants.MessageTypeEnum;

public record DmMessageResponseDto(
	UUID id,
	UUID dmId,
	UUID workspaceId,
	UUID senderId,
	UUID recipientId,
	String content,
	MessageTypeEnum messageType,
	Boolean edited,
	LocalDateTime createdAt,
	LocalDateTime updatedAt
) {

}
