package com.ticks.message.service;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.repository.ConversationMemberRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ConversationAccessGuard {

    private final ConversationMemberRepository conversationMemberRepository;

    public ConversationAccessGuard(ConversationMemberRepository conversationMemberRepository) {
        this.conversationMemberRepository = conversationMemberRepository;
    }

    public boolean isMember(ConversationEntity conversation, UUID userId) {
        return conversationMemberRepository.existsByConversation_IdAndUserId(conversation.getId(), userId);
    }

    public void ensureVisible(ConversationEntity conversation, UUID userId) {
        if (conversation.getVisibility() == ChannelVisibilityEnum.PUBLIC) {
            return;
        }
        if (!isMember(conversation, userId)) {
            throw new ForbiddenException("error.conversation.notMember");
        }
    }
}
