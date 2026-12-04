package com.ticks.message.command.message;

import com.ticks.message.command.input.UnfollowThreadInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.ConversationAccessGuard;
import com.ticks.message.service.ThreadFollowerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnfollowThreadCommandTest {

    @Mock
    private ThreadFollowerService threadFollowerService;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private ConversationAccessGuard conversationAccessGuard;

    @Mock
    private WorkspaceServiceClient workspaceServiceClient;

    private UnfollowThreadCommand command;

    @BeforeEach
    void setUp() {
        command = new UnfollowThreadCommand(threadFollowerService, messageRepository,
            conversationRepository, conversationAccessGuard, workspaceServiceClient);
    }

    private ConversationEntity channelConversation(UUID conversationId, UUID workspaceId) {
        ConversationEntity conversation = new ConversationEntity();
        conversation.setId(conversationId);
        conversation.setWorkspaceId(workspaceId);
        conversation.setType(ConversationTypeEnum.CHANNEL);
        return conversation;
    }

    @Test
    void executeUnfollowsValidThreadRoot() {
        UUID conversationId = UUID.randomUUID();
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity conversation = channelConversation(conversationId, UUID.randomUUID());
        MessageEntity thread = new MessageEntity();
        thread.setId(threadId);
        thread.setParent(null);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(messageRepository.findByIdAndConversation_Id(threadId, conversationId)).thenReturn(Optional.of(thread));

        assertThatCode(() -> command.execute(new UnfollowThreadInput(conversationId, threadId, userId)))
            .doesNotThrowAnyException();

        verify(threadFollowerService).unfollow(threadId, userId, conversationId);
        verify(workspaceServiceClient).getWorkspaceMemberRole(conversation.getWorkspaceId(), userId);
        verify(conversationAccessGuard).ensureVisible(conversation, userId);
    }

    @Test
    void executeRejectsThreadFromDifferentConversation() {
        UUID conversationId = UUID.randomUUID();
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity conversation = channelConversation(conversationId, UUID.randomUUID());

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(messageRepository.findByIdAndConversation_Id(threadId, conversationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> command.execute(new UnfollowThreadInput(conversationId, threadId, userId)))
            .isInstanceOf(NotFoundException.class);

        verify(threadFollowerService, never()).unfollow(threadId, userId, conversationId);
    }

    @Test
    void executeRejectsNestedReplyAsThreadRoot() {
        UUID conversationId = UUID.randomUUID();
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity conversation = channelConversation(conversationId, UUID.randomUUID());
        MessageEntity reply = new MessageEntity();
        reply.setId(threadId);
        reply.setParent(new MessageEntity());

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(messageRepository.findByIdAndConversation_Id(threadId, conversationId)).thenReturn(Optional.of(reply));

        assertThatThrownBy(() -> command.execute(new UnfollowThreadInput(conversationId, threadId, userId)))
            .isInstanceOf(NotFoundException.class);

        verify(threadFollowerService, never()).unfollow(threadId, userId, conversationId);
    }
}
