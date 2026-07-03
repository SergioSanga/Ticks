package com.ticks.message.command.message;

import com.ticks.message.command.input.SendChannelMessageInput;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessageService;
import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendChannelMessageCommandTest {

    @Mock
    private MessageService messageService;

    @Mock
    private RealtimeEventPublisher realtimeEventPublisher;

    @Mock
    private MessageEventPublisher messageEventPublisher;

    private SendChannelMessageCommand command;

    @BeforeEach
    void setUp() {
        command = new SendChannelMessageCommand(messageService, realtimeEventPublisher, messageEventPublisher);
    }

    @Test
    void executeSendsMessageAndPublishesToChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, null);
        MessageResponseDto response = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L
        );

        when(messageService.createChannelMessage(channelId, userId, request)).thenReturn(response);

        MessageResponseDto result = command.execute(new SendChannelMessageInput(channelId, userId, request));

        assertThat(result).isSameAs(response);
        verify(realtimeEventPublisher).publishToChannel(
            eq(ApiRoutes.TOPIC_CHANNELS + channelId),
            any(RealtimeEvent.class)
        );
    }
}
