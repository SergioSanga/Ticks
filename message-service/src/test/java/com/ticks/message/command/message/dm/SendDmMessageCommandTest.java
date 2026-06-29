package com.ticks.message.command.message.dm;

import com.ticks.message.command.input.SendDmMessageInput;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.service.DirectMessageService;
import com.ticks.message.service.MessageEventPublisher;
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
class SendDmMessageCommandTest {

    @Mock
    private DirectMessageService directMessageService;

    @Mock
    private RealtimeEventPublisher realtimeEventPublisher;

    @Mock
    private MessageEventPublisher messageEventPublisher;

    private SendDmMessageCommand command;

    @BeforeEach
    void setUp() {
        command = new SendDmMessageCommand(directMessageService, realtimeEventPublisher, messageEventPublisher);
    }

    @Test
    void executeSendsMessageAndPublishesToBothParticipants() {
        UUID dmId = UUID.randomUUID();
        UUID senderId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateDmMessageRequestDto request = new CreateDmMessageRequestDto("Hello", MessageTypeEnum.TEXT);
        DmMessageResponseDto response = new DmMessageResponseDto(
            UUID.randomUUID(), dmId, workspaceId, senderId, recipientId,
            "Hello", MessageTypeEnum.TEXT, false, now, now
        );

        when(directMessageService.sendMessage(dmId, senderId, request)).thenReturn(response);

        DmMessageResponseDto result = command.execute(new SendDmMessageInput(dmId, senderId, request));

        assertThat(result).isSameAs(response);
        verify(realtimeEventPublisher).publishToUser(eq(senderId.toString()), eq(ApiRoutes.QUEUE_DM), any(RealtimeEvent.class));
        verify(realtimeEventPublisher).publishToUser(eq(recipientId.toString()), eq(ApiRoutes.QUEUE_DM), any(RealtimeEvent.class));
    }
}
