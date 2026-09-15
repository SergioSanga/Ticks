package com.ticks.message.command.message;

import com.ticks.message.command.input.SetMessagePinnedInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessagePinResult;
import com.ticks.message.service.MessagePinService;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SetMessagePinnedCommandTest {
    @Mock MessagePinService service;
    @Mock RealtimeEventPublisher realtime;
    @Mock MessageEventPublisher notifications;
    private SetMessagePinnedCommand command;
    private final UUID userId = UUID.randomUUID();
    private final MessageResponseDto message = new MessageResponseDto(UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID(), UUID.randomUUID(), null, "Important", MessageTypeEnum.TEXT, false, true, false,
        LocalDateTime.now(), LocalDateTime.now(), 0L, List.of(), ConversationTypeEnum.CHANNEL);

    @BeforeEach
    void setUp() { command = new SetMessagePinnedCommand(service, realtime, notifications); }

    @Test
    void pinBroadcastsAndNotifiesChannelMembers() {
        List<UUID> recipients = List.of(UUID.randomUUID());
        when(service.setPinned(message.id(), userId, true)).thenReturn(new MessagePinResult(message, true, recipients));
        command.execute(new SetMessagePinnedInput(message.id(), userId, true));
        verify(realtime).publishToConversation(eq("/topic/conversations/" + message.conversationId()), any());
        verify(notifications).publishMessagePinned(message, userId, recipients);
    }

    @Test
    void unchangedPinDoesNotBroadcastOrNotify() {
        when(service.setPinned(message.id(), userId, true)).thenReturn(new MessagePinResult(message, false, List.of()));
        command.execute(new SetMessagePinnedInput(message.id(), userId, true));
        verifyNoInteractions(realtime, notifications);
    }

    @Test
    void unpinBroadcastsWithoutSendingPinNotification() {
        when(service.setPinned(message.id(), userId, false)).thenReturn(new MessagePinResult(message, true, List.of()));
        command.execute(new SetMessagePinnedInput(message.id(), userId, false));
        verify(realtime).publishToConversation(anyString(), any());
        verifyNoInteractions(notifications);
    }
}
