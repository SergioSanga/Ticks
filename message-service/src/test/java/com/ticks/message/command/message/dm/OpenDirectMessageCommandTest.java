package com.ticks.message.command.message.dm;

import com.ticks.message.command.input.OpenDirectMessageInput;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.service.DirectMessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpenDirectMessageCommandTest {

    @Mock
    private DirectMessageService directMessageService;

    private OpenDirectMessageCommand command;

    @BeforeEach
    void setUp() {
        command = new OpenDirectMessageCommand(directMessageService);
    }

    @Test
    void executeDelegatesOpenConversationToService() {
        UUID workspaceId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DirectMessageResponseDto expected = new DirectMessageResponseDto(
                UUID.randomUUID(), workspaceId, requesterId, targetUserId, now, now
        );

        when(directMessageService.openConversation(workspaceId, requesterId, targetUserId)).thenReturn(expected);

        DirectMessageResponseDto result = command.execute(new OpenDirectMessageInput(workspaceId, requesterId, targetUserId));

        assertThat(result).isSameAs(expected);
        verify(directMessageService).openConversation(workspaceId, requesterId, targetUserId);
    }
}
