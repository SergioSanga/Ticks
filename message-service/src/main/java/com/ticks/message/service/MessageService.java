package com.ticks.message.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;

public interface MessageService {

	MessageResponseDto createChannelMessage(UUID channelId, UUID userId, CreateMessageRequestDto request);

	MessageResponseDto editChannelMessage(UUID channelId, UUID messageId, UUID userId, UpdateMessageRequestDto request);

	MessageResponseDto deleteChannelMessage(UUID channelId, UUID messageId, UUID userId);

	List<MessageResponseDto> getChannelMessages(UUID channelId, UUID userId, LocalDateTime before, int limit);

	List<MessageResponseDto> getThreadReplies(UUID channelId, UUID messageId, UUID userId);

	List<UUID> getThreadParticipantIds(UUID messageId);

	Page<MessageResponseDto> searchMessages(
		UUID channelId, UUID userId,
		String query, LocalDate from,
		LocalDate to, UUID authorId, Pageable pageable
	);
}
