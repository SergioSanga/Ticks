package com.ticks.message.service.impl;

import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.dto.response.ConversationFileResponseDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.MessageFileEntity;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageFileRepository;
import com.ticks.message.service.ConversationAccessGuard;
import com.ticks.message.service.ConversationFileService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ConversationFileServiceImpl implements ConversationFileService {

    private final ConversationRepository conversationRepository;
    private final MessageFileRepository messageFileRepository;
    private final ConversationAccessGuard conversationAccessGuard;
    private final WorkspaceServiceClient workspaceServiceClient;

    public ConversationFileServiceImpl(ConversationRepository conversationRepository,
                                       MessageFileRepository messageFileRepository,
                                       ConversationAccessGuard conversationAccessGuard,
                                       WorkspaceServiceClient workspaceServiceClient) {
        this.conversationRepository = conversationRepository;
        this.messageFileRepository = messageFileRepository;
        this.conversationAccessGuard = conversationAccessGuard;
        this.workspaceServiceClient = workspaceServiceClient;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationFileResponseDto> listByConversation(UUID conversationId, UUID userId, int limit) {
        ConversationEntity conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new NotFoundException("error.conversation.notFound"));

        if (conversation.getType() == ConversationTypeEnum.CHANNEL) {
            workspaceServiceClient.getWorkspaceMemberRole(conversation.getWorkspaceId(), userId);
        }
        conversationAccessGuard.ensureVisible(conversation, userId);

        Pageable pageable = PageRequest.of(0, limit);
        return messageFileRepository
                .findByMessage_Conversation_IdAndMessage_ContentDeletedFalseAndDeletedFalseOrderByCreatedAtDesc(
                        conversationId, pageable)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ConversationFileResponseDto toResponse(MessageFileEntity file) {
        return new ConversationFileResponseDto(
                file.getFileItemId(),
                file.getFileName(),
                file.getMimeType(),
                file.getFileSize(),
                file.getMessage().getId(),
                file.getMessage().getUserId(),
                file.getCreatedAt());
    }
}
