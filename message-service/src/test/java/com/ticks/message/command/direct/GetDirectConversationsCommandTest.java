package com.ticks.message.command.direct;

import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.service.DirectConversationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetDirectConversationsCommandTest {

    @Mock
    private DirectConversationService directConversationService;

    private GetDirectConversationsCommand command;

    @BeforeEach
    void setUp() {
        command = new GetDirectConversationsCommand(directConversationService);
    }

    @Test
    void executeDelegatesGetConversationsToService() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<ConversationResponseDto> expected = List.of(
            new ConversationResponseDto(UUID.randomUUID(), workspaceId, Set.of(userId, UUID.randomUUID()), now, now, false)
        );

        when(directConversationService.getConversations(workspaceId, userId)).thenReturn(expected);

        List<ConversationResponseDto> result = command.execute(new GetDirectConversationsInput(workspaceId, userId));

        assertThat(result).isSameAs(expected);
        verify(directConversationService).getConversations(workspaceId, userId);
    }
}
