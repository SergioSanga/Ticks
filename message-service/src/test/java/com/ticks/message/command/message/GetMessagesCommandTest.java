package com.ticks.message.command.message;

import com.ticks.message.command.input.GetMessagesInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetMessagesCommandTest {

    @Mock
    private MessageService messageService;

    private GetMessagesCommand command;

    @BeforeEach
    void setUp() {
        command = new GetMessagesCommand(messageService);
    }

    @Test
    void executeDelegatesGetMessagesToServiceForChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<MessageResponseDto> expected = List.of(
                new MessageResponseDto(UUID.randomUUID(), channelId, UUID.randomUUID(), userId,
                        null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL)
        );

        when(messageService.getMessages(channelId, userId, null, 50)).thenReturn(expected);

        List<MessageResponseDto> result = command.execute(new GetMessagesInput(channelId, userId, null, 50));

        assertThat(result).isSameAs(expected);
        verify(messageService).getMessages(channelId, userId, null, 50);
    }

    @Test
    void executeDelegatesGetMessagesToServiceForDirectConversation() {
        UUID dmId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<MessageResponseDto> expected = List.of(
                new MessageResponseDto(UUID.randomUUID(), dmId, UUID.randomUUID(), userId,
                        null, "Hi", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.DIRECT)
        );

        when(messageService.getMessages(dmId, userId, null, 100)).thenReturn(expected);

        List<MessageResponseDto> result = command.execute(new GetMessagesInput(dmId, userId, null, 100));

        assertThat(result).isSameAs(expected);
        verify(messageService).getMessages(dmId, userId, null, 100);
    }
}
