package com.ticks.message.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.ConversationReadStateResponseDto;
import com.ticks.message.dto.response.ConversationUnreadCountDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.dto.response.UnreadStateResponseDto;
import com.ticks.message.dto.response.UnreadSummaryResponseDto;
import com.ticks.message.enums.SummaryMode;

public interface MessageService {

	MessageResponseDto sendMessage(UUID conversationId, UUID userId, CreateMessageRequestDto request);

	MessageResponseDto editMessage(UUID conversationId, UUID messageId, UUID userId, UpdateMessageRequestDto request);

	MessageResponseDto deleteMessage(UUID conversationId, UUID messageId, UUID userId);

	List<MessageResponseDto> getMessages(UUID conversationId, UUID userId, LocalDateTime before, int limit);

	List<MessageResponseDto> getThreadReplies(UUID conversationId, UUID messageId, UUID userId);

	MessageResponseDto getMessage(UUID conversationId, UUID messageId, UUID userId);

	ThreadNotificationContext getThreadNotificationContext(UUID conversationId, UUID threadId, UUID userId);

	Page<MessageResponseDto> searchMessages(
		UUID conversationId, UUID userId,
		String query, LocalDate from,
		LocalDate to, UUID authorId, Pageable pageable
	);

	Page<MessageResponseDto> searchMessagesInWorkspace(
		UUID workspaceId, UUID userId,
		String query, UUID channelId,
		LocalDate from, LocalDate to,
		UUID authorId, Pageable pageable
	);

	Page<MessageResponseDto> searchWithAi(
		UUID workspaceId, UUID userId,
		String query, UUID channelId,
		LocalDate from, LocalDate to,
		UUID authorId, int topK
	);

	UnreadStateResponseDto getUnreadState(UUID workspaceId, UUID userId, UUID conversationId);

	void markConversationRead(UUID workspaceId, UUID userId, UUID conversationId);

	UnreadSummaryResponseDto summarizeUnread(UUID workspaceId, UUID userId, UUID conversationId, SummaryMode mode);

	List<ConversationUnreadCountDto> getUnreadCounts(UUID workspaceId, UUID userId);

	ConversationReadStateResponseDto getReadState(UUID workspaceId, UUID userId, UUID conversationId);

	UnreadSummaryResponseDto summarizeConversation(UUID workspaceId, UUID userId, UUID conversationId, SummaryMode mode);

	default UnreadSummaryResponseDto summarizeUnread(UUID workspaceId, UUID userId, UUID conversationId) {
		return summarizeUnread(workspaceId, userId, conversationId, SummaryMode.BASIC);
	}
}
