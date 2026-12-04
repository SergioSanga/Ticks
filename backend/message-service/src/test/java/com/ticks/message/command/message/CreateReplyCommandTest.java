package com.ticks.message.command.message;

import com.ticks.message.command.input.CreateReplyInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessageService;
import com.ticks.message.service.ThreadFollowerService;
import com.ticks.message.service.ThreadNotificationContext;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateReplyCommandTest {

    @Mock
    private MessageService messageService;

    @Mock
    private RealtimeEventPublisher realtimeEventPublisher;

    @Mock
    private MessageEventPublisher messageEventPublisher;

    @Mock
    private ThreadFollowerService threadFollowerService;

    private CreateReplyCommand command;

    @BeforeEach
    void setUp() {
        command = new CreateReplyCommand(messageService, realtimeEventPublisher,
            messageEventPublisher, threadFollowerService);
    }

    @Test
    void executeAutoFollowsThreadAndPublishesReplyToActiveFollowersExcludingActor() {
        UUID conversationId = UUID.randomUUID();
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("A reply", MessageTypeEnum.TEXT, null, null);
        MessageResponseDto thread = new MessageResponseDto(
            threadId, conversationId, workspaceId, UUID.randomUUID(),
            null, "Thread root", MessageTypeEnum.TEXT, false, false, false, now, now, 1L, List.of(), ConversationTypeEnum.CHANNEL);
        MessageResponseDto reply = new MessageResponseDto(
            UUID.randomUUID(), conversationId, workspaceId, userId,
            threadId, "A reply", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);
        ThreadNotificationContext context = new ThreadNotificationContext(thread, "General");
        List<UUID> followerIds = List.of(UUID.randomUUID());

        when(messageService.getThreadNotificationContext(conversationId, threadId, userId)).thenReturn(context);
        when(messageService.sendMessage(eq(conversationId), eq(userId), any(CreateMessageRequestDto.class))).thenReturn(reply);
        when(threadFollowerService.activeFollowerIds(threadId, userId)).thenReturn(followerIds);

        MessageResponseDto result = command.execute(new CreateReplyInput(conversationId, threadId, userId, request));

        assertThat(result).isSameAs(reply);
        verify(threadFollowerService).autoFollow(threadId, userId, conversationId);
        verify(messageEventPublisher).publishThreadReply(reply, context, followerIds);
        verify(realtimeEventPublisher).publishToConversation(
            eq(WebSocketRoutes.TOPIC_CONVERSATIONS + conversationId),
            any(RealtimeEvent.class));
        verify(messageEventPublisher).publishMentions(reply, "A reply");
    }

    @Test
    void executeSendsReplyWithParentIdSetToThreadMessage() {
        UUID conversationId = UUID.randomUUID();
        UUID threadId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Nested reply", MessageTypeEnum.TEXT, null, null);
        MessageResponseDto thread = new MessageResponseDto(
            threadId, conversationId, workspaceId, UUID.randomUUID(),
            null, "Thread root", MessageTypeEnum.TEXT, false, false, false, now, now, 1L, List.of(), ConversationTypeEnum.CHANNEL);
        MessageResponseDto reply = new MessageResponseDto(
            UUID.randomUUID(), conversationId, workspaceId, userId,
            threadId, "Nested reply", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(messageService.getThreadNotificationContext(conversationId, threadId, userId))
            .thenReturn(new ThreadNotificationContext(thread, "General"));
        when(messageService.sendMessage(eq(conversationId), eq(userId), any(CreateMessageRequestDto.class))).thenReturn(reply);
        when(threadFollowerService.activeFollowerIds(threadId, userId)).thenReturn(List.of());

        command.execute(new CreateReplyInput(conversationId, threadId, userId, request));

        verify(messageService).sendMessage(eq(conversationId), eq(userId), eq(new CreateMessageRequestDto(
            "Nested reply", MessageTypeEnum.TEXT, threadId, null)));
    }
}
