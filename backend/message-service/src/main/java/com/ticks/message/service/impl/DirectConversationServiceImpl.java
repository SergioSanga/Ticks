package com.ticks.message.service.impl;

import java.util.List;
import java.util.UUID;

import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.mapper.ConversationMapper;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.service.DirectConversationService;

import java.util.Comparator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DirectConversationServiceImpl implements DirectConversationService {

	private final ConversationRepository conversationRepository;
	private final ConversationMapper conversationMapper;

	public DirectConversationServiceImpl(
        ConversationRepository conversationRepository,
        ConversationMapper conversationMapper
    ) {
        this.conversationRepository = conversationRepository;
        this.conversationMapper = conversationMapper;
    }

	@Override
	@Transactional
	public ConversationResponseDto openConversation(UUID workspaceId, UUID requesterId, UUID targetUserId) {
		String directKey = buildDirectKey(requesterId, targetUserId);
		ConversationEntity dm = conversationRepository
			.findByWorkspaceIdAndTypeAndDirectKeyAndDeletedFalse(workspaceId, ConversationTypeEnum.DIRECT, directKey)
			.orElseGet(() -> createConversation(workspaceId, requesterId, targetUserId, directKey));

		return conversationMapper.toResponse(dm, requesterId);
	}

	private String buildDirectKey(UUID userA, UUID userB) {
		return userA.toString().compareTo(userB.toString()) < 0
			? userA + ":" + userB
			: userB + ":" + userA;
	}

	private ConversationEntity createConversation(UUID workspaceId, UUID requesterId, UUID targetUserId, String directKey) {
		ConversationEntity dm = new ConversationEntity();
		dm.setWorkspaceId(workspaceId);
		dm.setType(ConversationTypeEnum.DIRECT);
		dm.setDirectKey(directKey);
		dm.setCreatedBy(requesterId);

		ConversationMemberEntity requester = new ConversationMemberEntity();
		requester.setConversation(dm);
		requester.setUserId(requesterId);
		dm.getMembers().add(requester);

		ConversationMemberEntity target = new ConversationMemberEntity();
		target.setConversation(dm);
		target.setUserId(targetUserId);
		dm.getMembers().add(target);

		return conversationRepository.save(dm);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ConversationResponseDto> getConversations(UUID workspaceId, UUID userId) {
		return conversationRepository.findAllByWorkspaceIdAndTypeAndMemberUserId(workspaceId, ConversationTypeEnum.DIRECT, userId)
			.stream()
			.map(conversation -> conversationMapper.toResponse(conversation, userId))
			.sorted(Comparator.comparing(ConversationResponseDto::pinned).reversed())
			.toList();
	}

	@Override
	@Transactional
	public ConversationResponseDto setPinned(UUID workspaceId, UUID conversationId, UUID userId, boolean pinned) {
		ConversationEntity dm = conversationRepository
			.findByIdAndWorkspaceIdAndDeletedFalse(conversationId, workspaceId)
			.orElseThrow(() -> new NotFoundException("error.conversation.notFound"));

		ConversationMemberEntity member = dm.getMembers().stream()
			.filter(m -> m.getUserId().equals(userId))
			.findFirst()
			.orElseThrow(() -> new NotFoundException("error.conversation.notMember"));

		member.setPinned(pinned);
		conversationRepository.save(dm);
		return conversationMapper.toResponse(dm, userId);
	}
}
