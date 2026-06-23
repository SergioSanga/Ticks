package com.ticks.message.service;

import java.util.UUID;

import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;

public interface MessageService {

	MessageResponseDto createChannelMessage(UUID workspaceId, UUID channelId, UUID userId, CreateMessageRequestDto request);
}
