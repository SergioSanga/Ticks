package com.ticks.message.command.message;

import com.ticks.message.command.input.SendMessageInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.repository.ConversationMemberRepository;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessageService;
import com.ticks.message.service.ThreadFollowerService;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendMessageCommandTest {

    @Mock
    private MessageService messageService;

    @Mock
    private RealtimeEventPublisher realtimeEventPublisher;

    @Mock
    private MessageEventPublisher messageEventPublisher;

    @Mock
    private ConversationMemberRepository conversationMemberRepository;

    @Mock
    private ThreadFollowerService threadFollowerService;

    private SendMessageCommand command;

    @BeforeEach
    void setUp() {
        command = new SendMessageCommand(messageService, realtimeEventPublisher, messageEventPublisher,
            conversationMemberRepository, threadFollowerService);
    }

    @Test
    void executeSendsChannelMessageAndPublishesMentions() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, null, null);
        MessageResponseDto response = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(messageService.sendMessage(channelId, userId, request)).thenReturn(response);

        MessageResponseDto result = command.execute(new SendMessageInput(channelId, userId, request));

        assertThat(result).isSameAs(response);
        verify(realtimeEventPublisher).publishToConversation(
            eq(WebSocketRoutes.TOPIC_CONVERSATIONS + channelId),
            any(RealtimeEvent.class)
        );
        verify(messageEventPublisher).publishMentions(response, "Hello");
        verify(messageEventPublisher, never()).publishDirectMessageCreated(any(), any());
    }

    @Test
    void executeSendsDirectMessageAndPublishesToOtherParticipant() {
        UUID dmId = UUID.randomUUID();
        UUID senderId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hi there", MessageTypeEnum.TEXT, null, null);
        MessageResponseDto response = new MessageResponseDto(
            UUID.randomUUID(), dmId, workspaceId, senderId,
            null, "Hi there", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.DIRECT);

        ConversationMemberEntity senderMember = new ConversationMemberEntity();
        senderMember.setUserId(senderId);
        ConversationMemberEntity recipientMember = new ConversationMemberEntity();
        recipientMember.setUserId(recipientId);

        when(messageService.sendMessage(dmId, senderId, request)).thenReturn(response);
        when(conversationMemberRepository.findByConversation_Id(dmId)).thenReturn(List.of(senderMember, recipientMember));

        MessageResponseDto result = command.execute(new SendMessageInput(dmId, senderId, request));

        assertThat(result).isSameAs(response);
        verify(messageEventPublisher).publishDirectMessageCreated(response, recipientId);
        verify(messageEventPublisher, never()).publishMentions(any(), any());
    }

    @Test
    void executeAutoFollowsThreadRootWhenMessageHasNoParent() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, null, null);
        MessageResponseDto response = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(messageService.sendMessage(channelId, userId, request)).thenReturn(response);

        command.execute(new SendMessageInput(channelId, userId, request));

        verify(threadFollowerService).autoFollow(response.id(), userId, channelId);
    }

    @Test
    void executeDoesNotAutoFollowWhenMessageIsReply() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("A reply", MessageTypeEnum.TEXT, null, null);
        MessageResponseDto response = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            UUID.randomUUID(), "A reply", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(messageService.sendMessage(channelId, userId, request)).thenReturn(response);

        command.execute(new SendMessageInput(channelId, userId, request));

        verify(threadFollowerService, never()).autoFollow(any(), any(), any());
    }
}
