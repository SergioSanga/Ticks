package com.ticks.message.command.message;

import com.ticks.message.command.input.DeleteMessageInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageService;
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
class DeleteMessageCommandTest {

    @Mock
    private MessageService messageService;

    @Mock
    private RealtimeEventPublisher realtimeEventPublisher;

    private DeleteMessageCommand command;

    @BeforeEach
    void setUp() {
        command = new DeleteMessageCommand(messageService, realtimeEventPublisher);
    }

    @Test
    void executeDeletesMessageAndPublishesToChannel() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        MessageResponseDto response = new MessageResponseDto(
            messageId, channelId, workspaceId, userId,
            null, "", MessageTypeEnum.TEXT, false, false, true, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(messageService.deleteMessage(channelId, messageId, userId)).thenReturn(response);

        MessageResponseDto result = command.execute(new DeleteMessageInput(channelId, messageId, userId));

        assertThat(result).isSameAs(response);
        verify(realtimeEventPublisher).publishToConversation(
            eq(WebSocketRoutes.TOPIC_CONVERSATIONS + channelId),
            any(RealtimeEvent.class)
        );
    }
}
