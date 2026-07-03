package com.ticks.message.command.message;

import com.ticks.message.command.input.GetChannelMessagesInput;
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
class GetChannelMessagesCommandTest {

    @Mock
    private MessageService messageService;

    private GetChannelMessagesCommand command;

    @BeforeEach
    void setUp() {
        command = new GetChannelMessagesCommand(messageService);
    }

    @Test
    void executeDelegatesGetChannelMessagesToService() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<MessageResponseDto> expected = List.of(
                new MessageResponseDto(UUID.randomUUID(), channelId, UUID.randomUUID(), userId,
                        null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L)
        );

        when(messageService.getChannelMessages(channelId, userId, null, 50)).thenReturn(expected);

        List<MessageResponseDto> result = command.execute(new GetChannelMessagesInput(channelId, userId, null, 50));

        assertThat(result).isSameAs(expected);
        verify(messageService).getChannelMessages(channelId, userId, null, 50);
    }
}
