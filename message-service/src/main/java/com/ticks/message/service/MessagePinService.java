package com.ticks.message.service;

import com.ticks.message.constants.ConversationRoleEnum;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.dto.response.PinnedMessagesResponseDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.mapper.MessageMapper;
import com.ticks.message.repository.ConversationMemberRepository;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessagePinService {
    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationMemberRepository memberRepository;
    private final WorkspaceServiceClient workspaceServiceClient;
    private final ConversationAccessGuard accessGuard;
    private final MessageMapper messageMapper;

    @Transactional
    public MessagePinResult setPinned(UUID messageId, UUID userId, boolean pinned) {
        MessageEntity message = messageRepository.findForPinUpdate(messageId)
            .orElseThrow(() -> new NotFoundException("error.message.notFound"));
        ConversationEntity channel = message.getConversation();
        String workspaceRole = requireChannelAccess(channel, userId);
        if (!canManage(channel.getId(), userId, workspaceRole)) {
            throw new ForbiddenException("error.message.pin.forbidden");
        }
        if (Boolean.TRUE.equals(message.getContentDeleted())) {
            throw new NotFoundException("error.message.notFound");
        }
        boolean changed = Boolean.TRUE.equals(message.getPinned()) != pinned;
        if (changed) {
            message.setPinned(pinned);
            messageRepository.flush();
        }
        List<UUID> recipients = changed && pinned
            ? memberRepository.findByConversation_Id(channel.getId()).stream()
                .map(ConversationMemberEntity::getUserId)
                .filter(memberId -> !memberId.equals(userId))
                .distinct().toList()
            : List.of();
        return new MessagePinResult(toResponse(message), changed, recipients);
    }

    @Transactional(readOnly = true)
    public PinnedMessagesResponseDto list(UUID channelId, UUID userId, Pageable pageable) {
        ConversationEntity channel = conversationRepository.findById(channelId)
            .orElseThrow(() -> new NotFoundException("error.conversation.notFound"));
        String workspaceRole = requireChannelAccess(channel, userId);
        var page = messageRepository.findByConversation_IdAndPinnedTrueAndContentDeletedFalse(channelId, pageable);
        return new PinnedMessagesResponseDto(page.getContent().stream().map(this::toResponse).toList(),
            page.getTotalElements(), page.hasNext(), canManage(channelId, userId, workspaceRole));
    }

    private String requireChannelAccess(ConversationEntity channel, UUID userId) {
        if (channel.getType() != ConversationTypeEnum.CHANNEL) {
            throw new BadRequestException("error.message.pin.channelOnly");
        }
        String role = workspaceServiceClient.getWorkspaceMemberRole(channel.getWorkspaceId(), userId);
        accessGuard.ensureVisible(channel, userId);
        return role;
    }

    private boolean canManage(UUID channelId, UUID userId, String workspaceRole) {
        if ("OWNER".equalsIgnoreCase(workspaceRole) || "ADMIN".equalsIgnoreCase(workspaceRole)) {
            return true;
        }
        return memberRepository.findByConversation_IdAndUserId(channelId, userId)
            .map(member -> member.getRole() == ConversationRoleEnum.OWNER
                || member.getRole() == ConversationRoleEnum.ADMIN)
            .orElse(false);
    }

    private MessageResponseDto toResponse(MessageEntity message) {
        var dto = messageMapper.toResponse(message);
        long replies = message.getParent() == null ? messageRepository.countByParent_Id(message.getId()) : 0;
        return new MessageResponseDto(dto.id(), dto.conversationId(), dto.workspaceId(), dto.userId(),
            dto.parentId(), dto.content(), dto.messageType(), dto.edited(), dto.pinned(), dto.contentDeleted(),
            dto.createdAt(), dto.updatedAt(), replies, dto.files(), dto.conversationType(), dto.reactions());
    }
}
