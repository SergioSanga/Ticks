package com.ticks.message.controller;

import com.ticks.message.command.input.GetUnreadStateInput;
import com.ticks.message.command.input.MarkConversationReadInput;
import com.ticks.message.command.input.SummarizeUnreadInput;
import com.ticks.message.command.message.GetUnreadStateCommand;
import com.ticks.message.command.message.MarkConversationReadCommand;
import com.ticks.message.command.message.SummarizeUnreadCommand;
import com.ticks.message.dto.response.UnreadStateResponseDto;
import com.ticks.message.dto.response.UnreadSummaryResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationUnreadControllerTest {

    @Mock
    private GetUnreadStateCommand getUnreadStateCommand;

    @Mock
    private MarkConversationReadCommand markConversationReadCommand;

    @Mock
    private SummarizeUnreadCommand summarizeUnreadCommand;

    private ConversationUnreadController controller;

    @BeforeEach
    void setUp() {
        controller = new ConversationUnreadController(getUnreadStateCommand, markConversationReadCommand,
            summarizeUnreadCommand);
    }

    @Test
    void unreadReturnsState() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UnreadStateResponseDto expected =
            new UnreadStateResponseDto(conversationId, 3, UUID.randomUUID());
        when(getUnreadStateCommand.execute(new GetUnreadStateInput(workspaceId, userId, conversationId)))
            .thenReturn(expected);

        ResponseEntity<UnreadStateResponseDto> response =
            controller.getUnreadState(workspaceId, userId, conversationId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(getUnreadStateCommand).execute(new GetUnreadStateInput(workspaceId, userId, conversationId));
    }

    @Test
    void readReturnsNoContent() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();

        ResponseEntity<Void> response =
            controller.markConversationRead(workspaceId, userId, conversationId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(markConversationReadCommand)
            .execute(new MarkConversationReadInput(workspaceId, userId, conversationId));
    }

    @Test
    void summarizeReturnsOk() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UnreadSummaryResponseDto expected =
            new UnreadSummaryResponseDto(conversationId, 3, 3, UUID.randomUUID(), "Resumen del equipo");
        when(summarizeUnreadCommand.execute(new SummarizeUnreadInput(workspaceId, userId, conversationId)))
            .thenReturn(expected);

        ResponseEntity<UnreadSummaryResponseDto> response =
            controller.summarizeUnread(workspaceId, userId, conversationId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(summarizeUnreadCommand).execute(new SummarizeUnreadInput(workspaceId, userId, conversationId));
    }
}
