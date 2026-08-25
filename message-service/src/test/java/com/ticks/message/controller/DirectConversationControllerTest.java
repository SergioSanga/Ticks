package com.ticks.message.controller;

import com.ticks.message.command.direct.GetDirectConversationsCommand;
import com.ticks.message.command.direct.OpenDirectConversationCommand;
import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.command.input.OpenDirectConversationInput;
import com.ticks.message.dto.response.ConversationResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DirectConversationControllerTest {

    @Mock
    private OpenDirectConversationCommand openDirectConversationCommand;

    @Mock
    private GetDirectConversationsCommand getDirectConversationsCommand;

    private DirectConversationController controller;

    @BeforeEach
    void setUp() {
        controller = new DirectConversationController(openDirectConversationCommand, getDirectConversationsCommand);
    }

    @Test
    void openExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationResponseDto expected = new ConversationResponseDto(
            UUID.randomUUID(), workspaceId, Set.of(userId, targetUserId), now, now);

        when(openDirectConversationCommand.execute(any())).thenReturn(expected);

        ResponseEntity<ConversationResponseDto> response = controller.open(workspaceId, targetUserId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(openDirectConversationCommand).execute(new OpenDirectConversationInput(workspaceId, userId, targetUserId));
    }

    @Test
    void listConversationsExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<ConversationResponseDto> expected = List.of(
            new ConversationResponseDto(UUID.randomUUID(), workspaceId, Set.of(userId, UUID.randomUUID()), now, now)
        );

        when(getDirectConversationsCommand.execute(any())).thenReturn(expected);

        ResponseEntity<List<ConversationResponseDto>> response = controller.listConversations(workspaceId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(getDirectConversationsCommand).execute(new GetDirectConversationsInput(workspaceId, userId));
    }
}
