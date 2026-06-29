package com.ticks.message.command.message.dm;

import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.service.DirectMessageService;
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
class GetDirectConversationsCommandTest {

    @Mock
    private DirectMessageService directMessageService;

    private GetDirectConversationsCommand command;

    @BeforeEach
    void setUp() {
        command = new GetDirectConversationsCommand(directMessageService);
    }

    @Test
    void executeDelegatesGetConversationsToService() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<DirectMessageResponseDto> expected = List.of(
            new DirectMessageResponseDto(UUID.randomUUID(), workspaceId, userId, UUID.randomUUID(), now, now)
        );

        when(directMessageService.getConversations(workspaceId, userId)).thenReturn(expected);

        List<DirectMessageResponseDto> result = command.execute(new GetDirectConversationsInput(workspaceId, userId));

        assertThat(result).isSameAs(expected);
        verify(directMessageService).getConversations(workspaceId, userId);
    }
}
