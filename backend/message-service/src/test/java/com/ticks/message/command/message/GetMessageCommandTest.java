package com.ticks.message.command.message;

import com.ticks.message.command.input.GetMessageInput;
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
class GetMessageCommandTest {

    @Mock
    private MessageService messageService;

    private GetMessageCommand command;

    @BeforeEach
    void setUp() {
        command = new GetMessageCommand(messageService);
    }

    @Test
    void executeFetchesMessageByIdForDeepLinking() {
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        MessageResponseDto response = new MessageResponseDto(
            messageId, conversationId, UUID.randomUUID(), userId,
            null, "Hello", MessageTypeEnum.TEXT, false, false, false,
            LocalDateTime.now(), LocalDateTime.now(), 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(messageService.getMessage(conversationId, messageId, userId)).thenReturn(response);

        MessageResponseDto result = command.execute(new GetMessageInput(conversationId, messageId, userId));

        assertThat(result).isSameAs(response);
        verify(messageService).getMessage(conversationId, messageId, userId);
    }
}
