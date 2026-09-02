package com.ticks.message.service;

import java.util.List;
import java.util.UUID;

import com.ticks.message.dto.response.ConversationResponseDto;

public interface DirectConversationService {

	ConversationResponseDto openConversation(
		UUID workspaceId,
		UUID requesterId,
		UUID targetUserId
	);

	List<ConversationResponseDto> getConversations(
		UUID workspaceId,
		UUID userId
	);

	ConversationResponseDto setPinned(UUID workspaceId, UUID conversationId, UUID userId, boolean pinned);
}
