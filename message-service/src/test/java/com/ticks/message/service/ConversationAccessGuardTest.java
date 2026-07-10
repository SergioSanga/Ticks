package com.ticks.message.service;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.repository.ConversationMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationAccessGuardTest {

    @Mock
    private ConversationMemberRepository conversationMemberRepository;

    private ConversationAccessGuard guard;

    @BeforeEach
    void setUp() {
        guard = new ConversationAccessGuard(conversationMemberRepository);
    }

    @Test
    void ensureVisibleAllowsAnyoneForPublicChannel() {
        ConversationEntity channel = conversation(ConversationTypeEnum.CHANNEL, ChannelVisibilityEnum.PUBLIC);
        UUID userId = UUID.randomUUID();

        guard.ensureVisible(channel, userId);

        verify(conversationMemberRepository, never()).existsByConversation_IdAndUserId(channel.getId(), userId);
    }

    @Test
    void ensureVisibleRequiresMembershipForPrivateChannel() {
        ConversationEntity channel = conversation(ConversationTypeEnum.CHANNEL, ChannelVisibilityEnum.PRIVATE);
        UUID userId = UUID.randomUUID();

        when(conversationMemberRepository.existsByConversation_IdAndUserId(channel.getId(), userId)).thenReturn(false);

        assertThatThrownBy(() -> guard.ensureVisible(channel, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.conversation.notMember");
    }

    @Test
    void ensureVisiblePassesForPrivateChannelWhenMember() {
        ConversationEntity channel = conversation(ConversationTypeEnum.CHANNEL, ChannelVisibilityEnum.PRIVATE);
        UUID userId = UUID.randomUUID();

        when(conversationMemberRepository.existsByConversation_IdAndUserId(channel.getId(), userId)).thenReturn(true);

        guard.ensureVisible(channel, userId);
    }

    @Test
    void ensureVisibleRequiresMembershipForDirectConversation() {
        ConversationEntity dm = conversation(ConversationTypeEnum.DIRECT, null);
        UUID userId = UUID.randomUUID();

        when(conversationMemberRepository.existsByConversation_IdAndUserId(dm.getId(), userId)).thenReturn(false);

        assertThatThrownBy(() -> guard.ensureVisible(dm, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.conversation.notMember");
    }

    @Test
    void ensureVisiblePassesForDirectConversationWhenParticipant() {
        ConversationEntity dm = conversation(ConversationTypeEnum.DIRECT, null);
        UUID userId = UUID.randomUUID();

        when(conversationMemberRepository.existsByConversation_IdAndUserId(dm.getId(), userId)).thenReturn(true);

        guard.ensureVisible(dm, userId);
    }

    @Test
    void isMemberDelegatesToIndexedRepositoryLookup() {
        ConversationEntity channel = conversation(ConversationTypeEnum.CHANNEL, ChannelVisibilityEnum.PRIVATE);
        UUID userId = UUID.randomUUID();

        when(conversationMemberRepository.existsByConversation_IdAndUserId(channel.getId(), userId)).thenReturn(true);

        assertThat(guard.isMember(channel, userId)).isTrue();
    }

    private ConversationEntity conversation(ConversationTypeEnum type, ChannelVisibilityEnum visibility) {
        ConversationEntity conversation = new ConversationEntity();
        conversation.setId(UUID.randomUUID());
        conversation.setType(type);
        conversation.setVisibility(visibility);
        return conversation;
    }
}
