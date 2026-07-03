package com.ticks.message.service.impl;

import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.service.MessageService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.mapper.MessageMapper;
import com.ticks.message.entity.ChannelEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.repository.ChannelRepository;
import com.ticks.message.repository.MessageRepository;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class MessageServiceImpl implements MessageService {
	
	private final ChannelRepository channelRepository;
	private final MessageRepository messageRepository;
	private final MessageMapper messageMapper;
	private final WorkspaceServiceClient workspaceServiceClient;

	public MessageServiceImpl(ChannelRepository channelRepository,
                              MessageRepository messageRepository,
                              MessageMapper messageMapper,
                              WorkspaceServiceClient workspaceServiceClient) {
        this.channelRepository = channelRepository;
        this.messageRepository = messageRepository;
        this.messageMapper = messageMapper;
        this.workspaceServiceClient = workspaceServiceClient;
    }

	@Override
	@Transactional
	public MessageResponseDto createChannelMessage(
		UUID channelId,
		UUID userId,
		CreateMessageRequestDto request) {

		ChannelEntity channel = channelRepository.findById(channelId)
				.orElseThrow(() -> new NotFoundException("error.channel.notFound"));

			ensureWorkspaceMember(channel.getWorkspaceId(), userId);
			ensureVisibleFor(channel, userId);

			MessageEntity message = messageMapper.toEntity(request);
			message.setChannel(channel);
			message.setUserId(userId);

			if (request.parentId() != null) {
				MessageEntity parent = messageRepository.findById(request.parentId())
						.orElseThrow(() -> new NotFoundException("error.message.parentNotFound"));
				message.setParent(parent);
			}

        	MessageEntity saved = messageRepository.save(message);

			log.info("User {} created message {} in channel {}", userId, saved.getId(), channelId);
        	return withReplyCount(messageMapper.toResponse(saved), 0L);
	}

	@Override
	@Transactional
	public MessageResponseDto editChannelMessage(
		UUID channelId,
		UUID messageId,
		UUID userId,
		UpdateMessageRequestDto request) {

		ChannelEntity channel = channelRepository.findById(channelId)
				.orElseThrow(() -> new NotFoundException("error.channel.notFound"));

		ensureWorkspaceMember(channel.getWorkspaceId(), userId);
		ensureVisibleFor(channel, userId);

		MessageEntity message = messageRepository.findByIdAndChannel_Id(messageId, channelId)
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
	public MessageResponseDto deleteChannelMessage(UUID channelId, UUID messageId, UUID userId) {
		ChannelEntity channel = channelRepository.findById(channelId)
				.orElseThrow(() -> new NotFoundException("error.channel.notFound"));

		ensureWorkspaceMember(channel.getWorkspaceId(), userId);
		ensureVisibleFor(channel, userId);

		MessageEntity message = messageRepository.findByIdAndChannel_Id(messageId, channelId)
				.orElseThrow(() -> new NotFoundException("error.message.notFound"));

		if (!userId.equals(message.getUserId())) {
			throw new ForbiddenException("error.message.delete.forbidden");
		}

		messageMapper.applyTombstone(message);

		MessageEntity saved = messageRepository.save(message);

		return withReplyCount(messageMapper.toResponse(saved), replyCountFor(saved));
	}

	@Override
	@Transactional(readOnly = true)
	public List<MessageResponseDto> getChannelMessages(UUID channelId, UUID userId, LocalDateTime before, int limit) {
		ChannelEntity channel = channelRepository.findById(channelId)
			.orElseThrow(() -> new NotFoundException("error.channel.notFound"));

		ensureWorkspaceMember(channel.getWorkspaceId(), userId);
		ensureVisibleFor(channel, userId);

		Pageable pageable = PageRequest.of(0, limit);
		List<MessageEntity> messages = before != null
			? messageRepository.findByChannel_IdAndCreatedAtBeforeOrderByCreatedAtDesc(channelId, before, pageable)
			: messageRepository.findByChannel_IdOrderByCreatedAtDesc(channelId, pageable);
		Collections.reverse(messages);

		Map<UUID, Long> replyCounts = replyCountsByParent(messages);

		return messages.stream()
			.map(message -> withReplyCount(messageMapper.toResponse(message),
				replyCounts.getOrDefault(message.getId(), 0L)))
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<MessageResponseDto> getThreadReplies(UUID channelId, UUID messageId, UUID userId) {
		ChannelEntity channel = channelRepository.findById(channelId)
			.orElseThrow(() -> new NotFoundException("error.channel.notFound"));
		ensureWorkspaceMember(channel.getWorkspaceId(), userId);
		ensureVisibleFor(channel, userId);
		messageRepository.findById(messageId)
			.orElseThrow(() -> new NotFoundException("error.message.notFound"));
		return messageRepository.findByParent_IdOrderByCreatedAtAsc(messageId)
			.stream()
			.map(reply -> withReplyCount(messageMapper.toResponse(reply), 0L))
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<UUID> getThreadParticipantIds(UUID messageId) {
		return messageRepository.findByIdOrParent_Id(messageId, messageId).stream()
			.map(MessageEntity::getUserId)
			.distinct()
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Page<MessageResponseDto> searchMessages(UUID channelId, UUID userId, String query, LocalDate from, LocalDate to, UUID authorId, Pageable pageable) {
		ChannelEntity channel = channelRepository.findById(channelId)
				.orElseThrow(() -> new NotFoundException("error.channel.notFound"));
		ensureWorkspaceMember(channel.getWorkspaceId(), userId);
		ensureVisibleFor(channel, userId);
		LocalDateTime fromDateTime = from != null ? from.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0, 0);
		LocalDateTime toDateTime = to != null ? to.atTime(23, 59, 59) : LocalDateTime.of(9999, 12, 31, 23, 59, 59);
		Page<MessageEntity> page = authorId != null
			? messageRepository.searchByContentAndAuthor(channelId, query.trim(), fromDateTime, toDateTime, authorId, pageable)
			: messageRepository.searchByContent(channelId, query.trim(), fromDateTime, toDateTime, pageable);
		return page.map(message -> withReplyCount(messageMapper.toResponse(message), 0L));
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
		return new MessageResponseDto(
			dto.id(), dto.channelId(), dto.workspaceId(), dto.userId(), dto.parentId(),
			dto.content(), dto.messageType(), dto.edited(), dto.pinned(), dto.contentDeleted(),
			dto.createdAt(), dto.updatedAt(), replyCount);
	}

	private void ensureWorkspaceMember(UUID workspaceId, UUID userId) {
		workspaceServiceClient.getWorkspaceMemberRole(workspaceId, userId);
	}

	private boolean isMember(ChannelEntity channel, UUID userId) {
        return channel.getMembers().stream()
                .anyMatch(member -> userId.equals(member.getUserId()));
    }

    private void ensureVisibleFor(ChannelEntity channel, UUID userId) {
        if (channel.getType() == ChannelTypeEnum.PUBLIC) {
            return;
        }
        if (!isMember(channel, userId)) {
            throw new ForbiddenException("error.channel.notMember");
        }
    }
}
