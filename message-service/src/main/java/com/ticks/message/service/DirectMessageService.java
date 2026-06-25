package com.ticks.message.service;

import java.util.List;
import java.util.UUID;

import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.dto.response.DmMessageResponseDto;

public interface DirectMessageService {

	DirectMessageResponseDto openConversation(
		UUID workspaceId,
		UUID requesterId,
		UUID targetUserId
	);

	List<DirectMessageResponseDto> getConversations(
		UUID workspaceId,
		UUID userId
	);

	DmMessageResponseDto sendMessage(
		UUID workspaceId, 
		UUID dmId,
		UUID senderId,
		CreateDmMessageRequestDto request
	);

	List<DmMessageResponseDto> getMessages(
		UUID workspaceId,
		UUID dmId,
		UUID requesterId
	);
}
