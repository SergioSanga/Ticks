package com.ticks.message.service.impl;

import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.ConversationReadStateResponseDto;
import com.ticks.message.dto.response.ConversationUnreadCountDto;
import com.ticks.message.dto.response.MemberReadStateDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.dto.response.ReactionAggregateDto;
import com.ticks.message.dto.response.UnreadStateResponseDto;
import com.ticks.message.dto.response.UnreadSummaryResponseDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.entity.MessageFileEntity;
import com.ticks.message.entity.MessageReactionEntity;
import com.ticks.message.enums.SummaryMode;
import com.ticks.message.exception.AiServiceException;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.exception.DownstreamServiceException;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.aiservice.client.AiServiceFeignClient;
import com.ticks.message.gateway.aiservice.client.GroqAssistantClient;
import com.ticks.message.gateway.aiservice.dto.request.AiSearchRequest;
import com.ticks.message.gateway.aiservice.dto.request.AiSummarizeRequest;
import com.ticks.message.gateway.aiservice.dto.response.AiSearchResponse;
import com.ticks.message.gateway.aiservice.dto.response.AiSearchResult;
import com.ticks.message.gateway.aiservice.dto.response.AiSummarizeResponse;
import com.ticks.message.gateway.fileservice.dto.response.FileItemDto;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.mapper.MessageMapper;
import com.ticks.message.repository.ConversationMemberRepository;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageReactionRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.ConversationAccessGuard;
import com.ticks.message.service.MessageAttachmentResolver;
import com.ticks.message.service.MessageService;
import com.ticks.message.service.ThreadNotificationContext;
import com.ticks.message.service.UserBlockService;

import lombok.extern.slf4j.Slf4j;

import feign.FeignException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.SocketTimeoutException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
public class MessageServiceImpl implements MessageService {

	static final int MIN_SUMMARY_UNREAD = 2;
	static final int MAX_SUMMARY_MESSAGES = 100;
	static final int MAX_SUMMARY_CHARS = 3000;

	private final ConversationRepository conversationRepository;
	private final MessageRepository messageRepository;
	private final MessageMapper messageMapper;
	private final WorkspaceServiceClient workspaceServiceClient;
	private final MessageAttachmentResolver messageAttachmentResolver;
	private final ConversationAccessGuard conversationAccessGuard;
	private final UserBlockService userBlockService;
	private final MessageReactionRepository messageReactionRepository;
	private final AiServiceFeignClient aiServiceFeignClient;
	private final GroqAssistantClient groqAssistantClient;
	private final ConversationMemberRepository conversationMemberRepository;

	public MessageServiceImpl(ConversationRepository conversationRepository,
                              MessageRepository messageRepository,
                              MessageMapper messageMapper,
                              WorkspaceServiceClient workspaceServiceClient,
                              MessageAttachmentResolver messageAttachmentResolver,
                              ConversationAccessGuard conversationAccessGuard,
                              UserBlockService userBlockService,
                              MessageReactionRepository messageReactionRepository,
                              AiServiceFeignClient aiServiceFeignClient,
                              ConversationMemberRepository conversationMemberRepository) {
        this(conversationRepository, messageRepository, messageMapper, workspaceServiceClient,
            messageAttachmentResolver, conversationAccessGuard, userBlockService, messageReactionRepository,
            aiServiceFeignClient, conversationMemberRepository, null);
    }

    @Autowired
    public MessageServiceImpl(ConversationRepository conversationRepository,
                              MessageRepository messageRepository,
                              MessageMapper messageMapper,
                              WorkspaceServiceClient workspaceServiceClient,
                              MessageAttachmentResolver messageAttachmentResolver,
                              ConversationAccessGuard conversationAccessGuard,
                              UserBlockService userBlockService,
                              MessageReactionRepository messageReactionRepository,
                              AiServiceFeignClient aiServiceFeignClient,
                              ConversationMemberRepository conversationMemberRepository,
                              GroqAssistantClient groqAssistantClient) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.messageMapper = messageMapper;
        this.workspaceServiceClient = workspaceServiceClient;
        this.messageAttachmentResolver = messageAttachmentResolver;
        this.conversationAccessGuard = conversationAccessGuard;
        this.userBlockService = userBlockService;
        this.messageReactionRepository = messageReactionRepository;
        this.aiServiceFeignClient = aiServiceFeignClient;
        this.conversationMemberRepository = conversationMemberRepository;
        this.groqAssistantClient = groqAssistantClient;
    }

	@Override
	@Transactional
	public MessageResponseDto sendMessage(
		UUID conversationId,
		UUID userId,
		CreateMessageRequestDto request) {

		ConversationEntity conversation = findConversation(conversationId);

		ensureWorkspaceMemberIfChannel(conversation, userId);
		ensureNotBlockedForDirect(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);

		MessageEntity message = messageMapper.toEntity(request);
		message.setConversation(conversation);
		message.setUserId(userId);

		if (request.parentId() != null) {
			MessageEntity parent = messageRepository.findByIdAndConversation_Id(request.parentId(), conversationId)
					.orElseThrow(() -> new NotFoundException("error.message.parentNotFound"));
			if (parent.getParent() != null) {
				throw new NotFoundException("error.message.parentNotFound");
			}
			message.setParent(parent);
		}

		attachFiles(message, conversation.getWorkspaceId(), request.fileItemIds());

		MessageEntity saved = messageRepository.save(message);

		log.info("User {} created message {} in conversation {}", userId, saved.getId(), conversationId);
		return withReplyCount(messageMapper.toResponse(saved), 0L);
	}

	@Override
	@Transactional
	public MessageResponseDto editMessage(
		UUID conversationId,
		UUID messageId,
		UUID userId,
		UpdateMessageRequestDto request) {

		ConversationEntity conversation = findConversation(conversationId);

		ensureWorkspaceMemberIfChannel(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);

		MessageEntity message = messageRepository.findByIdAndConversation_Id(messageId, conversationId)
				.orElseThrow(() -> new NotFoundException("error.message.notFound"));

		if (!userId.equals(message.getUserId())) {
			throw new ForbiddenException("error.message.edit.forbidden");
		}

		messageMapper.updateEntityFromRequest(request, message);
		message.setEdited(true);

		MessageEntity saved = messageRepository.save(message);

		return withReplyCount(messageMapper.toResponse(saved), replyCountFor(saved));
	}

	@Override
	@Transactional
	public MessageResponseDto deleteMessage(UUID conversationId, UUID messageId, UUID userId) {
		ConversationEntity conversation = findConversation(conversationId);

		ensureWorkspaceMemberIfChannel(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);

		MessageEntity message = messageRepository.findByIdAndConversation_Id(messageId, conversationId)
				.orElseThrow(() -> new NotFoundException("error.message.notFound"));

		if (!userId.equals(message.getUserId())) {
			throw new ForbiddenException("error.message.delete.forbidden");
		}

		messageMapper.applyTombstone(message);

		MessageEntity saved = messageRepository.save(message);

		workspaceServiceClient.clearTasksByMessage(messageId);

		return withReplyCount(messageMapper.toResponse(saved), replyCountFor(saved));
	}

	@Override
	@Transactional(readOnly = true)
	public List<MessageResponseDto> getMessages(UUID conversationId, UUID userId, LocalDateTime before, int limit) {
		ConversationEntity conversation = findConversation(conversationId);

		ensureWorkspaceMemberIfChannel(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);

		Pageable pageable = PageRequest.of(0, limit);
		List<MessageEntity> messages = before != null
			? messageRepository.findByConversation_IdAndCreatedAtBeforeOrderByCreatedAtDesc(conversationId, before, pageable)
			: messageRepository.findByConversation_IdOrderByCreatedAtDesc(conversationId, pageable);
		Collections.reverse(messages);

		Map<UUID, Long> replyCounts = replyCountsByParent(messages);
		Map<UUID, List<ReactionAggregateDto>> reactions = reactionsByMessage(messages, userId);

		return messages.stream()
			.map(message -> withDetails(messageMapper.toResponse(message),
				replyCounts.getOrDefault(message.getId(), 0L),
				reactions.getOrDefault(message.getId(), List.of())))
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<MessageResponseDto> getThreadReplies(UUID conversationId, UUID messageId, UUID userId) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureWorkspaceMemberIfChannel(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);
		findThreadRoot(conversationId, messageId);
		List<MessageEntity> replies = messageRepository.findByParent_IdOrderByCreatedAtAsc(messageId);
		Map<UUID, List<ReactionAggregateDto>> reactions = reactionsByMessage(replies, userId);
		return replies.stream()
			.map(reply -> withDetails(messageMapper.toResponse(reply), 0L,
				reactions.getOrDefault(reply.getId(), List.of())))
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public MessageResponseDto getMessage(UUID conversationId, UUID messageId, UUID userId) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureWorkspaceMemberIfChannel(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);
		MessageEntity message = messageRepository.findByIdAndConversation_Id(messageId, conversationId)
			.orElseThrow(() -> new NotFoundException("error.message.notFound"));
		return withDetails(messageMapper.toResponse(message), replyCountFor(message),
			reactionsFor(message, userId));
	}

	@Override
	@Transactional(readOnly = true)
	public ThreadNotificationContext getThreadNotificationContext(UUID conversationId, UUID threadId, UUID userId) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureWorkspaceMemberIfChannel(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);
		MessageEntity thread = findThreadRoot(conversationId, threadId);
		return new ThreadNotificationContext(
			withReplyCount(messageMapper.toResponse(thread), replyCountFor(thread)),
			conversation.getName());
	}

	@Override
	@Transactional(readOnly = true)
	public Page<MessageResponseDto> searchMessages(UUID conversationId, UUID userId, String query, LocalDate from, LocalDate to, UUID authorId, Pageable pageable) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureWorkspaceMemberIfChannel(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);
		LocalDateTime fromDateTime = from != null ? from.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0, 0);
		LocalDateTime toDateTime = to != null ? to.atTime(23, 59, 59) : LocalDateTime.of(9999, 12, 31, 23, 59, 59);
		String escapedQuery = query.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
		Page<MessageEntity> page = authorId != null
			? messageRepository.searchByContentAndAuthor(conversationId, escapedQuery, fromDateTime, toDateTime, authorId, pageable)
			: messageRepository.searchByContent(conversationId, escapedQuery, fromDateTime, toDateTime, pageable);
		Map<UUID, List<ReactionAggregateDto>> reactions = reactionsByMessage(page.getContent(), userId);
		return page.map(message -> withDetails(messageMapper.toResponse(message), 0L,
			reactions.getOrDefault(message.getId(), List.of())));
	}

	@Override
	@Transactional(readOnly = true)
	public Page<MessageResponseDto> searchMessagesInWorkspace(
			UUID workspaceId, UUID userId,
			String query, UUID channelId,
			LocalDate from, LocalDate to,
			UUID authorId, Pageable pageable) {
		LocalDateTime fromDateTime = from != null ? from.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0, 0);
		LocalDateTime toDateTime = to != null ? to.plusDays(1).atStartOfDay() : LocalDateTime.of(10000, 1, 1, 0, 0);
		String escapedQuery = query.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
		Page<MessageEntity> page = authorId != null
			? messageRepository.searchByContentAndAuthorInWorkspace(workspaceId, userId, channelId, escapedQuery, fromDateTime, toDateTime, authorId, pageable)
			: messageRepository.searchByContentInWorkspace(workspaceId, userId, channelId, escapedQuery, fromDateTime, toDateTime, pageable);
		Map<UUID, List<ReactionAggregateDto>> reactions = reactionsByMessage(page.getContent(), userId);
		return page.map(message -> withDetails(messageMapper.toResponse(message), 0L,
			reactions.getOrDefault(message.getId(), List.of())));
	}

	@Override
	@Transactional(readOnly = true)
	public Page<MessageResponseDto> searchWithAi(
			UUID workspaceId, UUID userId,
			String query, UUID channelId,
			LocalDate from, LocalDate to,
			UUID authorId, int topK) {
		if (channelId != null) {
			ConversationEntity conversation = findConversation(channelId);
			ensureWorkspaceMemberIfChannel(conversation, userId);
			conversationAccessGuard.ensureVisible(conversation, userId);
		}

		long startedAt = System.currentTimeMillis();
		AiSearchResponse aiResponse = callAiSearch(new AiSearchRequest(
			query, topK,
			workspaceId.toString(), userId.toString(),
			channelId != null ? channelId.toString() : null,
			authorId != null ? authorId.toString() : null,
			from != null ? from.toString() : null,
			to != null ? to.toString() : null));

		List<AiSearchResult> aiResults = aiResponse.results();
		if (aiResults.isEmpty()) {
			log.info("AI search returned no results in {} ms", System.currentTimeMillis() - startedAt);
			return new PageImpl<>(Collections.emptyList());
		}

		List<UUID> orderedIds = new ArrayList<>(aiResults.size());
		for (AiSearchResult result : aiResults) {
			try {
				orderedIds.add(UUID.fromString(result.id()));
			} catch (RuntimeException exception) {
				log.warn("AI service returned an invalid message id");
				throw new AiServiceException("error.ai.invalidResponse");
			}
		}

		List<MessageEntity> messages = messageRepository.findForAiResults(orderedIds, workspaceId, userId);
		Map<UUID, Integer> positions = new HashMap<>();
		for (int index = 0; index < orderedIds.size(); index++) {
			positions.putIfAbsent(orderedIds.get(index), index);
		}
		messages.sort(Comparator.comparing(message ->
			positions.getOrDefault(message.getId(), Integer.MAX_VALUE)));

		Map<UUID, List<ReactionAggregateDto>> reactions = reactionsByMessage(messages, userId);
		List<MessageResponseDto> content = messages.stream()
			.map(message -> withDetails(messageMapper.toResponse(message), 0L,
				reactions.getOrDefault(message.getId(), List.of())))
			.toList();

		log.info("AI search finished: requested={} returned={} durationMs={}",
			orderedIds.size(), content.size(), System.currentTimeMillis() - startedAt);
		return new PageImpl<>(content, PageRequest.of(0, Math.max(content.size(), 1)), content.size());
	}

	@Override
	@Transactional(readOnly = true)
	public UnreadStateResponseDto getUnreadState(UUID workspaceId, UUID userId, UUID conversationId) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureConversationUnreadScope(conversation, workspaceId, userId);
		ConversationMemberEntity member = loadMember(conversationId, userId);
		LocalDateTime since = unreadBaseline(member);
		long count = messageRepository.countUnread(conversationId, userId, since);
		UUID firstUnreadMessageId = count == 0 ? null
			: messageRepository.findUnread(conversationId, userId, since, PageRequest.of(0, 1))
				.stream()
				.findFirst()
				.map(MessageEntity::getId)
				.orElse(null);
		return new UnreadStateResponseDto(conversationId, (int) count, firstUnreadMessageId);
	}

	@Override
	@Transactional
	public void markConversationRead(UUID workspaceId, UUID userId, UUID conversationId) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureConversationUnreadScope(conversation, workspaceId, userId);
		conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId)
			.ifPresent(member -> {
				member.setLastReadAt(LocalDateTime.now());
				conversationMemberRepository.save(member);
			});
	}

	@Override
	@Transactional(readOnly = true)
	public List<ConversationUnreadCountDto> getUnreadCounts(UUID workspaceId, UUID userId) {
		return messageRepository.countUnreadByConversation(workspaceId, userId)
			.stream()
			.map(view -> new ConversationUnreadCountDto(view.getConversationId(), view.getUnreadCount()))
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public ConversationReadStateResponseDto getReadState(UUID workspaceId, UUID userId, UUID conversationId) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureConversationUnreadScope(conversation, workspaceId, userId);
		List<MemberReadStateDto> members = conversationMemberRepository.findByConversation_Id(conversationId)
			.stream()
			.filter(member -> !member.getUserId().equals(userId))
			.map(member -> new MemberReadStateDto(member.getUserId(), member.getLastReadAt()))
			.toList();
		return new ConversationReadStateResponseDto(conversationId, members);
	}

	private void ensureConversationUnreadScope(ConversationEntity conversation, UUID workspaceId, UUID userId) {
		if (!conversation.getWorkspaceId().equals(workspaceId)) {
			throw new NotFoundException("error.conversation.notFound");
		}
		ensureWorkspaceMemberIfChannel(conversation, userId);
		conversationAccessGuard.ensureVisible(conversation, userId);
	}

	private ConversationMemberEntity loadMember(UUID conversationId, UUID userId) {
		return conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId)
			.orElseThrow(() -> new ForbiddenException("error.conversation.notMember"));
	}

	private LocalDateTime unreadBaseline(ConversationMemberEntity member) {
		return member.getLastReadAt() != null ? member.getLastReadAt() : member.getJoinedAt();
	}

	@Override
	@Transactional(readOnly = true)
	public UnreadSummaryResponseDto summarizeUnread(UUID workspaceId, UUID userId, UUID conversationId,
			SummaryMode mode) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureConversationUnreadScope(conversation, workspaceId, userId);
		ConversationMemberEntity member = loadMember(conversationId, userId);
		LocalDateTime since = unreadBaseline(member);
		long unread = messageRepository.countUnread(conversationId, userId, since);
		if (unread < MIN_SUMMARY_UNREAD) {
			throw new BadRequestException("error.unread.notEnoughUnread");
		}
		UUID firstUnreadMessageId = messageRepository
			.findUnread(conversationId, userId, since, PageRequest.of(0, 1))
			.stream()
			.findFirst()
			.map(MessageEntity::getId)
			.orElse(null);
		List<MessageEntity> latest = new ArrayList<>(messageRepository.findUnreadLatest(
			conversationId, userId, since, PageRequest.of(0, MAX_SUMMARY_MESSAGES)));
		Collections.reverse(latest);
		List<String> contents = trimToCharCap(
			latest.stream()
				.map(MessageEntity::getContent)
				.filter(content -> content != null && !content.isBlank())
				.toList());
		if (contents.isEmpty()) {
			throw new BadRequestException("error.unread.notEnoughUnread");
		}
		String summary = mode == SummaryMode.ADVANCED
			? callAdvancedSummarize(contents)
			: callAiSummarize(new AiSummarizeRequest(
				contents, userId.toString(), workspaceId.toString(), conversationId.toString())).summary();
		return new UnreadSummaryResponseDto(conversationId, (int) unread, contents.size(),
			firstUnreadMessageId, summary.trim());
	}

	@Override
	@Transactional(readOnly = true)
	public UnreadSummaryResponseDto summarizeConversation(UUID workspaceId, UUID userId, UUID conversationId,
			SummaryMode mode) {
		ConversationEntity conversation = findConversation(conversationId);
		ensureConversationUnreadScope(conversation, workspaceId, userId);
		List<MessageEntity> latest = new ArrayList<>(messageRepository.findByConversation_IdOrderByCreatedAtDesc(
			conversationId, PageRequest.of(0, MAX_SUMMARY_MESSAGES)));
		Collections.reverse(latest);
		List<String> contents = trimToCharCap(
			latest.stream()
				.map(MessageEntity::getContent)
				.filter(content -> content != null && !content.isBlank())
				.toList());
		if (contents.size() < MIN_SUMMARY_UNREAD) {
			throw new BadRequestException("error.summary.notEnoughMessages");
		}
		String summary = mode == SummaryMode.ADVANCED
			? callAdvancedSummarize(contents)
			: callAiSummarize(new AiSummarizeRequest(
				contents, userId.toString(), workspaceId.toString(), conversationId.toString())).summary();
		return new UnreadSummaryResponseDto(conversationId, 0, contents.size(), null, summary.trim());
	}

	private List<String> trimToCharCap(List<String> orderedAsc) {
		if (orderedAsc.isEmpty()) {
			return orderedAsc;
		}
		int total = 0;
		int keepFrom = orderedAsc.size();
		for (int index = orderedAsc.size() - 1; index >= 0; index--) {
			int length = orderedAsc.get(index).length() + 1;
			if (total + length > MAX_SUMMARY_CHARS) {
				break;
			}
			total += length;
			keepFrom = index;
		}
		if (keepFrom == orderedAsc.size()) {
			return List.of(orderedAsc.get(orderedAsc.size() - 1));
		}
		return new ArrayList<>(orderedAsc.subList(keepFrom, orderedAsc.size()));
	}

	private AiSummarizeResponse callAiSummarize(AiSummarizeRequest request) {
		try {
			AiSummarizeResponse response = aiServiceFeignClient.summarize(request);
			if (response == null || response.summary() == null || response.summary().isBlank()) {
				log.warn("AI service returned an invalid summarize response");
				throw new AiServiceException("error.unread.aiInvalidResponse");
			}
			return response;
		} catch (AiServiceException exception) {
			throw exception;
		} catch (DownstreamServiceException exception) {
			log.warn("AI summarize downstream error HTTP {}: {}",
				exception.getDownstreamStatus(), exception.getMessage());
			throw new AiServiceException("error.unread.aiUnavailable");
		} catch (FeignException exception) {
			if (isTimeout(exception)) {
				log.warn("AI summarize call timed out");
				throw new AiServiceException("error.unread.aiTimeout");
			}
			log.warn("AI summarize call failed: {}", exception.getMessage());
			throw new AiServiceException("error.unread.aiUnavailable");
		}
	}

	private String callAdvancedSummarize(List<String> contents) {
		if (groqAssistantClient == null || !groqAssistantClient.isConfigured()) {
			log.warn("Advanced summary requested but Groq is not configured");
			throw new AiServiceException("error.unread.aiUnavailable");
		}
		try {
			String summary = groqAssistantClient.summarize(contents);
			if (summary == null || summary.isBlank()) {
				log.warn("Groq returned an invalid summarize response");
				throw new AiServiceException("error.unread.aiInvalidResponse");
			}
			return summary;
		} catch (AiServiceException exception) {
			throw exception;
		} catch (DownstreamServiceException exception) {
			log.warn("Groq summarize downstream error HTTP {}: {}",
				exception.getDownstreamStatus(), exception.getMessage());
			throw new AiServiceException("error.unread.aiUnavailable");
		} catch (FeignException exception) {
			if (isTimeout(exception)) {
				log.warn("Groq summarize call timed out");
				throw new AiServiceException("error.unread.aiTimeout");
			}
			log.warn("Groq summarize call failed: {}", exception.getMessage());
			throw new AiServiceException("error.unread.aiUnavailable");
		}
	}

	private AiSearchResponse callAiSearch(AiSearchRequest request) {
		try {
			AiSearchResponse response = aiServiceFeignClient.search(request);
			if (response == null || response.results() == null) {
				log.warn("AI service returned an invalid response body");
				throw new AiServiceException("error.ai.invalidResponse");
			}
			return response;
		} catch (AiServiceException exception) {
			throw exception;
		} catch (DownstreamServiceException exception) {
			log.warn("AI service returned HTTP {}: {}",
				exception.getDownstreamStatus(), exception.getMessage());
			throw new AiServiceException("error.ai.unavailable");
		} catch (FeignException exception) {
			if (isTimeout(exception)) {
				log.warn("AI service call timed out");
				throw new AiServiceException("error.ai.timeout");
			}
			log.warn("AI service call failed: {}", exception.getMessage());
			throw new AiServiceException("error.ai.unavailable");
		}
	}

	private boolean isTimeout(Throwable exception) {
		Throwable current = exception;
		while (current != null) {
			if (current instanceof SocketTimeoutException) {
				return true;
			}
			String message = current.getMessage();
			if (message != null) {
				String lower = message.toLowerCase();
				if (lower.contains("timed out") || lower.contains("timeout")) {
					return true;
				}
			}
			current = current.getCause();
		}
		return false;
	}

	private ConversationEntity findConversation(UUID conversationId) {
		return conversationRepository.findById(conversationId)
				.orElseThrow(() -> new NotFoundException("error.conversation.notFound"));
	}

	private MessageEntity findThreadRoot(UUID conversationId, UUID threadId) {
		MessageEntity thread = messageRepository.findByIdAndConversation_Id(threadId, conversationId)
			.orElseThrow(() -> new NotFoundException("error.message.notFound"));
		if (thread.getParent() != null) {
			throw new NotFoundException("error.message.notFound");
		}
		return thread;
	}

	private void ensureWorkspaceMemberIfChannel(ConversationEntity conversation, UUID userId) {
		if (conversation.getType() == ConversationTypeEnum.CHANNEL) {
			workspaceServiceClient.getWorkspaceMemberRole(conversation.getWorkspaceId(), userId);
		}
	}

	private void ensureNotBlockedForDirect(ConversationEntity conversation, UUID userId) {
		if (conversation.getType() != ConversationTypeEnum.DIRECT) {
			return;
		}
		boolean blocked = conversation.getMembers().stream()
				.map(ConversationMemberEntity::getUserId)
				.filter(memberId -> !memberId.equals(userId))
				.anyMatch(other -> userBlockService.isBlockedBetween(userId, other));
		if (blocked) {
			throw new ForbiddenException("error.block.blocked");
		}
	}

	private Map<UUID, Long> replyCountsByParent(List<MessageEntity> messages) {
		List<UUID> rootIds = messages.stream()
			.filter(message -> message.getParent() == null)
			.map(MessageEntity::getId)
			.toList();
		if (rootIds.isEmpty()) {
			return Map.of();
		}
		return messageRepository.findByParent_IdIn(rootIds).stream()
			.collect(Collectors.groupingBy(reply -> reply.getParent().getId(), Collectors.counting()));
	}

	private long replyCountFor(MessageEntity message) {
		if (message.getParent() != null) {
			return 0L;
		}
		return messageRepository.findByParent_IdIn(List.of(message.getId())).size();
	}

	private MessageResponseDto withReplyCount(MessageResponseDto dto, long replyCount) {
		return withDetails(dto, replyCount, List.of());
	}

	private MessageResponseDto withDetails(MessageResponseDto dto, long replyCount,
										   List<ReactionAggregateDto> reactions) {
		return new MessageResponseDto(
			dto.id(), dto.conversationId(), dto.workspaceId(), dto.userId(), dto.parentId(),
			dto.content(), dto.messageType(), dto.edited(), dto.pinned(), dto.contentDeleted(),
			dto.createdAt(), dto.updatedAt(), replyCount, dto.files(), dto.conversationType(), reactions);
	}

	private Map<UUID, List<ReactionAggregateDto>> reactionsByMessage(List<MessageEntity> messages, UUID userId) {
		List<UUID> messageIds = messages.stream().map(MessageEntity::getId).toList();
		if (messageIds.isEmpty()) {
			return Map.of();
		}
		return messageReactionRepository.findByMessageIdIn(messageIds).stream()
			.collect(Collectors.groupingBy(reaction -> reaction.getMessage().getId(),
				Collectors.collectingAndThen(Collectors.toList(), reactions -> aggregate(reactions, userId))));
	}

	private List<ReactionAggregateDto> reactionsFor(MessageEntity message, UUID userId) {
		return aggregate(messageReactionRepository.findByMessageId(message.getId()), userId);
	}

	private List<ReactionAggregateDto> aggregate(List<MessageReactionEntity> reactions, UUID userId) {
		return reactions.stream()
			.collect(Collectors.groupingBy(MessageReactionEntity::getEmoji, LinkedHashMap::new, Collectors.toList()))
			.entrySet().stream()
			.map(entry -> new ReactionAggregateDto(
				entry.getKey(),
				entry.getValue().size(),
				entry.getValue().stream().anyMatch(reaction -> reaction.getUserId().equals(userId))))
			.sorted(Comparator.comparingLong(ReactionAggregateDto::count).reversed()
				.thenComparing(ReactionAggregateDto::emoji))
			.toList();
	}

	private void attachFiles(MessageEntity message, UUID workspaceId, List<UUID> fileItemIds) {
		List<FileItemDto> files = messageAttachmentResolver.resolve(workspaceId, fileItemIds);
		if (files.isEmpty()) {
			return;
		}
		for (int i = 0; i < files.size(); i++) {
			FileItemDto file = files.get(i);
			message.getFiles().add(new MessageFileEntity(message, file.id(), i, file.name(), file.mimeType(), file.fileSize()));
		}
		message.setMessageType(MessageTypeEnum.fromMimeType(files.get(0).mimeType()));
	}
}
