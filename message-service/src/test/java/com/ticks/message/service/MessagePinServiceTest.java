package com.ticks.message.service;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.ConversationRoleEnum;
import com.ticks.message.constants.ConversationTypeEnum;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessagePinServiceTest {
    @Mock MessageRepository messages;
    @Mock ConversationRepository conversations;
    @Mock ConversationMemberRepository members;
    @Mock WorkspaceServiceClient workspace;
    @Mock ConversationAccessGuard access;
    private MessagePinService service;
    private final UUID userId = UUID.randomUUID();
    private ConversationEntity channel;
    private MessageEntity message;

    @BeforeEach
    void setUp() {
        service = new MessagePinService(messages, conversations, members, workspace, access,
            Mappers.getMapper(MessageMapper.class));
        channel = new ConversationEntity();
        channel.setId(UUID.randomUUID());
        channel.setWorkspaceId(UUID.randomUUID());
        channel.setType(ConversationTypeEnum.CHANNEL);
        channel.setVisibility(ChannelVisibilityEnum.PUBLIC);
        message = new MessageEntity();
        message.setId(UUID.randomUUID());
        message.setConversation(channel);
        message.setUserId(UUID.randomUUID());
        message.setContent("Important message");
    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN"})
    void workspaceAdministratorsCanPinOtherMembersMessages(String role) {
        givenMessage(role);
        var result = service.setPinned(message.getId(), userId, true);
        assertThat(result.changed()).isTrue();
        assertThat(result.message().pinned()).isTrue();
        verify(messages).flush();
        verify(access).ensureVisible(channel, userId);
    }

    @ParameterizedTest
    @EnumSource(value = ConversationRoleEnum.class, names = {"OWNER", "ADMIN"})
    void channelManagersCanPin(ConversationRoleEnum role) {
        givenMessage("MEMBER");
        var member = member(userId, role);
        when(members.findByConversation_IdAndUserId(channel.getId(), userId)).thenReturn(Optional.of(member));
        assertThat(service.setPinned(message.getId(), userId, true).changed()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void ordinaryMembersCannotPinOrUnpin(boolean pinned) {
        givenMessage("MEMBER");
        when(members.findByConversation_IdAndUserId(channel.getId(), userId))
            .thenReturn(Optional.of(member(userId, ConversationRoleEnum.MEMBER)));
        assertThatThrownBy(() -> service.setPinned(message.getId(), userId, pinned))
            .isInstanceOf(ForbiddenException.class);
        verify(messages, never()).flush();
    }

    @Test
    void repeatedPinDoesNotCreateAnotherChangeOrNotificationRecipients() {
        givenMessage("ADMIN");
        UUID recipient = UUID.randomUUID();
        when(members.findByConversation_Id(channel.getId())).thenReturn(List.of(
            member(userId, ConversationRoleEnum.ADMIN), member(recipient, ConversationRoleEnum.MEMBER)));
        var first = service.setPinned(message.getId(), userId, true);
        var repeated = service.setPinned(message.getId(), userId, true);
        assertThat(first.recipientIds()).containsExactly(recipient);
        assertThat(repeated.changed()).isFalse();
        assertThat(repeated.recipientIds()).isEmpty();
        verify(messages, times(1)).flush();
    }

    @Test
    void repeatedUnpinIsIdempotent() {
        givenMessage("ADMIN");
        message.setPinned(true);
        assertThat(service.setPinned(message.getId(), userId, false).message().pinned()).isFalse();
        assertThat(service.setPinned(message.getId(), userId, false).changed()).isFalse();
        verify(messages, times(1)).flush();
        verify(members, never()).findByConversation_Id(channel.getId());
    }

    @Test
    void rejectsDeletedMessages() {
        givenMessage("ADMIN");
        message.setContentDeleted(true);
        assertThatThrownBy(() -> service.setPinned(message.getId(), userId, true)).isInstanceOf(NotFoundException.class);
        verify(messages, never()).flush();
    }

    @Test
    void rejectsDirectMessages() {
        channel.setType(ConversationTypeEnum.DIRECT);
        when(messages.findForPinUpdate(message.getId())).thenReturn(Optional.of(message));
        assertThatThrownBy(() -> service.setPinned(message.getId(), userId, true)).isInstanceOf(BadRequestException.class);
        verifyNoInteractions(workspace);
    }

    @Test
    void rejectsNonMembersOfPrivateChannelsEvenIfWorkspaceAdmin() {
        givenMessage("ADMIN");
        channel.setVisibility(ChannelVisibilityEnum.PRIVATE);
        doThrow(new ForbiddenException("error.conversation.notMember")).when(access).ensureVisible(channel, userId);
        assertThatThrownBy(() -> service.setPinned(message.getId(), userId, true)).isInstanceOf(ForbiddenException.class);
        verify(messages, never()).flush();
    }

    @Test
    void rejectsNonMembersOfWorkspace() {
        when(messages.findForPinUpdate(message.getId())).thenReturn(Optional.of(message));
        when(workspace.getWorkspaceMemberRole(channel.getWorkspaceId(), userId))
            .thenThrow(new ForbiddenException("error.conversation.notMember"));
        assertThatThrownBy(() -> service.setPinned(message.getId(), userId, true)).isInstanceOf(ForbiddenException.class);
        verify(messages, never()).flush();
    }

    @Test
    void listingReturnsTotalIndependentOfPageSizeAndReadOnlyPermission() {
        var pageable = PageRequest.of(0, 1);
        message.setPinned(true);
        when(conversations.findById(channel.getId())).thenReturn(Optional.of(channel));
        when(workspace.getWorkspaceMemberRole(channel.getWorkspaceId(), userId)).thenReturn("MEMBER");
        when(messages.findByConversation_IdAndPinnedTrueAndContentDeletedFalse(channel.getId(), pageable))
            .thenReturn(new PageImpl<>(List.of(message), pageable, 3));
        var result = service.list(channel.getId(), userId, pageable);
        assertThat(result.messages()).hasSize(1);
        assertThat(result.totalCount()).isEqualTo(3);
        assertThat(result.hasMore()).isTrue();
        assertThat(result.canManage()).isFalse();
    }

    private void givenMessage(String role) {
        when(messages.findForPinUpdate(message.getId())).thenReturn(Optional.of(message));
        when(workspace.getWorkspaceMemberRole(channel.getWorkspaceId(), userId)).thenReturn(role);
    }

    private ConversationMemberEntity member(UUID id, ConversationRoleEnum role) {
        var member = new ConversationMemberEntity();
        member.setUserId(id);
        member.setRole(role);
        return member;
    }
}
