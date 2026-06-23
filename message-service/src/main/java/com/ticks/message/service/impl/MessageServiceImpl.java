package com.ticks.message.service.impl;

import com.ticks.message.service.MessageService;
import com.ticks.message.util.function.MessageManager;

import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.mapper.MessageMapper;
import com.ticks.message.model.entity.ChannelEntity;
import com.ticks.message.model.entity.MessageEntity;
import com.ticks.message.model.repository.AuditManager;
import com.ticks.message.model.repository.ChannelRepository;
import com.ticks.message.model.repository.MessageRepository;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class MessageServiceImpl implements MessageService {
	
	private final ChannelRepository channelRepository;
	private final MessageRepository messageRepository;
	private final MessageMapper messageMapper;
	private final AuditManager auditManager;
    private final MessageManager messageManager;

	public MessageServiceImpl(ChannelRepository channelRepository,
                              MessageRepository messageRepository,
                              MessageMapper messageMapper,
                              AuditManager auditManager,
                              MessageManager messageManager) {
        this.channelRepository = channelRepository;
        this.messageRepository = messageRepository;
        this.messageMapper = messageMapper;
        this.auditManager = auditManager;
        this.messageManager = messageManager;
    }

	@Override
	@Transactional
	public MessageResponseDto createChannelMessage(
		UUID workspaceId, 
		UUID channelId, 
		UUID userId, 
		CreateMessageRequestDto request) {

			ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
				.orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));
			
			if (!isMember(channel, userId)) {
				throw new ForbiddenException(messageManager.getMessage("error.channel.notMember"));
			}

			MessageEntity message = new MessageEntity();
			message.setChannel(channel);
			message.setUserId(userId);
			message.setContent(request.content().trim());
			message.setMessageType(request.messageType() != null ? request.messageType() : MessageTypeEnum.TEXT);

			if (request.parentId() != null) {
				MessageEntity parent = messageRepository.findById(request.parentId())
						.orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.message.parentNotFound")));
				message.setParent(parent);
        	}

			auditManager.audit(message);
        	MessageEntity saved = messageRepository.save(message);

			log.info("User {} created message {} in channel {}", userId, saved.getId(), channelId);
        	return messageMapper.toResponse(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public List<MessageResponseDto> getChannelMessages(UUID workspaceId, UUID channelId, UUID userId) {
		ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
			.orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

		if (!isMember(channel, userId)) {
			throw new ForbiddenException(messageManager.getMessage("error.channel.notMember"));
		}

		return messageRepository.findByChannel_IdAndDeletedFalseOrderByCreatedAtAsc(channelId)
			.stream()
			.map(messageMapper::toResponse)
			.toList();
	}

	private boolean isMember(ChannelEntity channel, UUID userId) {
        return channel.getMembers().stream()
                .anyMatch(member -> userId.equals(member.getUserId()));
    }
}
