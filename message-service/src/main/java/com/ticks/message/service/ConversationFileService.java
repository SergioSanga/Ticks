package com.ticks.message.service;

import com.ticks.message.dto.response.ConversationFileResponseDto;

import java.util.List;
import java.util.UUID;

public interface ConversationFileService {

    List<ConversationFileResponseDto> listByConversation(UUID conversationId, UUID userId, int limit);
}
