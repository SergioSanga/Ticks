package com.ticks.message.service.impl;

import java.util.List;
import java.util.UUID;

import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.entity.DirectMessageEntity;
import com.ticks.message.entity.DmMessageEntity;
import com.ticks.message.mapper.DirectMessageMapper;
import com.ticks.message.mapper.DmMessageMapper;
import com.ticks.message.repository.DirectMessageRepository;
import com.ticks.message.repository.DmMessageRepository;
import com.ticks.message.service.DirectMessageService;

import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DirectMessageServiceImpl implements DirectMessageService {

	private final DirectMessageRepository directMessageRepository;
	private final DmMessageRepository dmMessageRepository;
	private final DirectMessageMapper directMessageMapper;
	private final DmMessageMapper dmMessageMapper;

	public DirectMessageServiceImpl(
        DirectMessageRepository directMessageRepository,
        DmMessageRepository dmMessageRepository,
        DirectMessageMapper directMessageMapper,
        DmMessageMapper dmMessageMapper
    ) {
        this.directMessageRepository = directMessageRepository;
        this.dmMessageRepository = dmMessageRepository;
        this.directMessageMapper = directMessageMapper;
        this.dmMessageMapper = dmMessageMapper;
    }

	@Override
	@Transactional
	public DirectMessageResponseDto openConversation(UUID workspaceId, UUID requesterId, UUID targetUserId) {
		DirectMessageEntity dm = directMessageRepository
			.findConversation(workspaceId, requesterId, targetUserId)
			.orElseGet(() -> createConversation(workspaceId, requesterId, targetUserId));
		
		return directMessageMapper.toResponse(dm);
	}

	private DirectMessageEntity createConversation(UUID workspaceId, UUID user1Id, UUID user2Id) {
		DirectMessageEntity dm  = new DirectMessageEntity();
		dm.setWorkspaceId(workspaceId);

		if (user1Id.toString().compareTo(user2Id.toString()) < 0) {
			dm.setUser1Id(user1Id);
			dm.setUser2Id(user2Id);
		} else {
			dm.setUser1Id(user2Id);
			dm.setUser2Id(user1Id);
		}

		return directMessageRepository.save(dm);
	}

	@Override
	@Transactional(readOnly = true)
	public List<DirectMessageResponseDto> getConversations(UUID workspaceId, UUID userId) {
		return directMessageRepository.findAllByWorkspaceAndUser(workspaceId, userId)
			.stream()
			.map(directMessageMapper::toResponse)
			.toList();
	}

	@Override
	@Transactional
	public DmMessageResponseDto sendMessage(UUID workspaceId, UUID dmId, UUID senderId, CreateDmMessageRequestDto request) {
		DirectMessageEntity dm = getParticipantConversation(workspaceId, dmId, senderId);

		DmMessageEntity message = new DmMessageEntity();
		message.setDirectMessage(dm);
		message.setSenderId(senderId);
		message.setContent(request.content().trim());
		message.setMessageType(request.messageType() != null ? request.messageType() : MessageTypeEnum.TEXT);

		DmMessageEntity saved = dmMessageRepository.save(message);

		return dmMessageMapper.toResponse(saved);
	}

	private boolean isParticipant(DirectMessageEntity dm, UUID userId) {
		return userId.equals(dm.getUser1Id()) || userId.equals(dm.getUser2Id());
	}

	@Override
	@Transactional(readOnly = true)
	public List<DmMessageResponseDto> getMessages(UUID workspaceId, UUID dmId, UUID requesterId) {
		getParticipantConversation(workspaceId, dmId, requesterId);

		return dmMessageRepository
			.findByDirectMessage_IdAndDeletedFalseOrderByCreatedAtAsc(dmId)
			.stream()
			.map(dmMessageMapper::toResponse)
			.toList();
	}

	private DirectMessageEntity getParticipantConversation(UUID workspaceId, UUID dmId, UUID userId) {
		DirectMessageEntity dm = directMessageRepository.findById(dmId)
			.orElseThrow(() -> new NotFoundException("error.dm.notFound"));

		if (!dm.getWorkspaceId().equals(workspaceId)) {
			throw new NotFoundException("error.dm.notFound");
		}

		if (!isParticipant(dm, userId)) {
			throw new ForbiddenException("error.dm.notParticipant");
		}

		return dm;
	}
}
