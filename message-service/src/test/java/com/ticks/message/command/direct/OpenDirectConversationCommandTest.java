package com.ticks.message.command.direct;

import com.ticks.message.command.input.OpenDirectConversationInput;
import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.service.DirectConversationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpenDirectConversationCommandTest {

    @Mock
    private DirectConversationService directConversationService;

    private OpenDirectConversationCommand command;

    @BeforeEach
    void setUp() {
        command = new OpenDirectConversationCommand(directConversationService);
    }

    @Test
    void executeDelegatesOpenConversationToService() {
        UUID workspaceId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationResponseDto expected = new ConversationResponseDto(
                UUID.randomUUID(), workspaceId, Set.of(requesterId, targetUserId), now, now, false
        );

        when(directConversationService.openConversation(workspaceId, requesterId, targetUserId)).thenReturn(expected);

        ConversationResponseDto result = command.execute(new OpenDirectConversationInput(workspaceId, requesterId, targetUserId));

        assertThat(result).isSameAs(expected);
        verify(directConversationService).openConversation(workspaceId, requesterId, targetUserId);
    }
}
