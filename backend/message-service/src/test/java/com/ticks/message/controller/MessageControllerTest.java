package com.ticks.message.controller;

import com.ticks.message.command.input.DeleteMessageInput;
import com.ticks.message.command.input.EditMessageInput;
import com.ticks.message.command.input.GetMessagesInput;
import com.ticks.message.command.input.SearchMessagesInput;
import com.ticks.message.command.input.SendMessageInput;
import com.ticks.message.command.message.CreateReplyCommand;
import com.ticks.message.command.message.DeleteMessageCommand;
import com.ticks.message.command.message.EditMessageCommand;
import com.ticks.message.command.message.GetMessagesCommand;
import com.ticks.message.command.message.GetThreadRepliesCommand;
import com.ticks.message.command.message.SearchMessagesCommand;
import com.ticks.message.command.message.SendMessageCommand;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageControllerTest {

    @Mock
    private SendMessageCommand sendMessageCommand;

    @Mock
    private GetMessagesCommand getMessagesCommand;

    @Mock
    private SearchMessagesCommand searchMessagesCommand;

    @Mock
    private CreateReplyCommand createReplyCommand;

    @Mock
    private GetThreadRepliesCommand getThreadRepliesCommand;

    @Mock
    private EditMessageCommand editMessageCommand;

    @Mock
    private DeleteMessageCommand deleteMessageCommand;

    private MessageController controller;

    @BeforeEach
    void setUp() {
        controller = new MessageController(sendMessageCommand, getMessagesCommand, searchMessagesCommand, createReplyCommand, getThreadRepliesCommand, editMessageCommand, deleteMessageCommand);
    }

    @Test
    void sendReturnsCreatedResponse() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, null, null);
        MessageResponseDto expected = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(sendMessageCommand.execute(any())).thenReturn(expected);

        ResponseEntity<MessageResponseDto> response = controller.send(userId, channelId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(expected);
        verify(sendMessageCommand).execute(new SendMessageInput(channelId, userId, request));
    }

    @Test
    void editReturnsOkResponse() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Hello, edited");
        MessageResponseDto expected = new MessageResponseDto(
            messageId, channelId, workspaceId, userId,
            null, "Hello, edited", MessageTypeEnum.TEXT, true, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(editMessageCommand.execute(any())).thenReturn(expected);

        ResponseEntity<MessageResponseDto> response = controller.edit(userId, channelId, messageId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(editMessageCommand).execute(new EditMessageInput(channelId, messageId, userId, request));
    }

    @Test
    void deleteReturnsOkResponse() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        MessageResponseDto expected = new MessageResponseDto(
            messageId, channelId, workspaceId, userId,
            null, "", MessageTypeEnum.TEXT, false, false, true, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(deleteMessageCommand.execute(any())).thenReturn(expected);

        ResponseEntity<MessageResponseDto> response = controller.delete(userId, channelId, messageId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(deleteMessageCommand).execute(new DeleteMessageInput(channelId, messageId, userId));
    }

    @Test
    void listReturnsOkResponse() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<MessageResponseDto> expected = List.of(
            new MessageResponseDto(UUID.randomUUID(), channelId, workspaceId, userId,
                null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL)
        );

        when(getMessagesCommand.execute(any())).thenReturn(expected);

        ResponseEntity<List<MessageResponseDto>> response = controller.list(userId, channelId, null, 50);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(getMessagesCommand).execute(new GetMessagesInput(channelId, userId, null, 50));
    }

    @Test
    void searchReturnsOkResponseWithPagedResults() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        String query = "hello";
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        Pageable pageable = PageRequest.of(0, 20);
        Page<MessageResponseDto> expected = new PageImpl<>(List.of(
            new MessageResponseDto(UUID.randomUUID(), channelId, workspaceId, userId,
                null, "hello world", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL)
        ));

        when(searchMessagesCommand.execute(any())).thenReturn(expected);

        ResponseEntity<Page<MessageResponseDto>> response = controller.search(userId, channelId, query, from, to, null, pageable);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(searchMessagesCommand).execute(new SearchMessagesInput(channelId, userId, query, from, to, null, pageable));
    }

    @Test
    void searchWithAuthorMeFiltersToCurrentUser() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        String query = "hello";
        Pageable pageable = PageRequest.of(0, 20);
        Page<MessageResponseDto> expected = new PageImpl<>(List.of(
            new MessageResponseDto(UUID.randomUUID(), channelId, workspaceId, userId,
                null, "hello world", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL)
        ));

        when(searchMessagesCommand.execute(any())).thenReturn(expected);

        ResponseEntity<Page<MessageResponseDto>> response = controller.search(userId, channelId, query, null, null, "me", pageable);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(searchMessagesCommand).execute(new SearchMessagesInput(channelId, userId, query, null, null, userId, pageable));
    }

    @Test
    void searchWithoutDatesReturnsOkResponse() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        String query = "hello";
        Pageable pageable = PageRequest.of(0, 20);
        Page<MessageResponseDto> expected = new PageImpl<>(List.of(
            new MessageResponseDto(UUID.randomUUID(), channelId, workspaceId, userId,
                null, "hello world", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL)
        ));

        when(searchMessagesCommand.execute(any())).thenReturn(expected);

        ResponseEntity<Page<MessageResponseDto>> response = controller.search(userId, channelId, query, null, null, null, pageable);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(searchMessagesCommand).execute(new SearchMessagesInput(channelId, userId, query, null, null, null, pageable));
    }
}
