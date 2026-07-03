package com.ticks.message.controller;

import com.ticks.message.command.input.DeleteDmMessageInput;
import com.ticks.message.command.input.EditDmMessageInput;
import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.command.input.GetDmMessagesInput;
import com.ticks.message.command.input.OpenDirectMessageInput;
import com.ticks.message.command.input.SendDmMessageInput;
import com.ticks.message.command.message.dm.DeleteDmMessageCommand;
import com.ticks.message.command.message.dm.EditDmMessageCommand;
import com.ticks.message.command.message.dm.GetDirectConversationsCommand;
import com.ticks.message.command.message.dm.GetDmMessagesCommand;
import com.ticks.message.command.message.dm.OpenDirectMessageCommand;
import com.ticks.message.command.message.dm.SendDmMessageCommand;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.dto.response.DmMessageResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DirectMessageControllerTest {

    @Mock
    private OpenDirectMessageCommand openDirectMessageCommand;

    @Mock
    private SendDmMessageCommand sendDmMessageCommand;

    @Mock
    private GetDirectConversationsCommand getDirectConversationsCommand;

    @Mock
    private GetDmMessagesCommand getDmMessagesCommand;

    @Mock
    private EditDmMessageCommand editDmMessageCommand;

    @Mock
    private DeleteDmMessageCommand deleteDmMessageCommand;

    private DirectMessageController controller;

    @BeforeEach
    void setUp() {
        controller = new DirectMessageController(
            openDirectMessageCommand,
            sendDmMessageCommand,
            getDirectConversationsCommand,
            getDmMessagesCommand,
            editDmMessageCommand,
            deleteDmMessageCommand
        );
    }

    @Test
    void openExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DirectMessageResponseDto expected = new DirectMessageResponseDto(
            UUID.randomUUID(), workspaceId, userId, targetUserId, now, now
        );

        when(openDirectMessageCommand.execute(any())).thenReturn(expected);

        ResponseEntity<DirectMessageResponseDto> response = controller.open(workspaceId, targetUserId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(openDirectMessageCommand).execute(new OpenDirectMessageInput(workspaceId, userId, targetUserId));
    }

    @Test
    void listConversationsExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<DirectMessageResponseDto> expected = List.of(
            new DirectMessageResponseDto(UUID.randomUUID(), workspaceId, userId, UUID.randomUUID(), now, now)
        );

        when(getDirectConversationsCommand.execute(any())).thenReturn(expected);

        ResponseEntity<List<DirectMessageResponseDto>> response = controller.listConversations(workspaceId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(getDirectConversationsCommand).execute(new GetDirectConversationsInput(workspaceId, userId));
    }

    @Test
    void sendMessageExecutesCommandAndReturnsCreatedResponse() {
        UUID dmId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateDmMessageRequestDto request = new CreateDmMessageRequestDto("Hello", MessageTypeEnum.TEXT);
        DmMessageResponseDto expected = new DmMessageResponseDto(
            UUID.randomUUID(), dmId, workspaceId, userId, UUID.randomUUID(),
            "Hello", MessageTypeEnum.TEXT, false, now, now
        );

        when(sendDmMessageCommand.execute(any())).thenReturn(expected);

        ResponseEntity<DmMessageResponseDto> response = controller.sendMessage(userId, dmId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(expected);
        verify(sendDmMessageCommand).execute(new SendDmMessageInput(dmId, userId, request));
    }

    @Test
    void listMessagesExecutesCommandAndReturnsOkResponse() {
        UUID dmId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<DmMessageResponseDto> expected = List.of(
            new DmMessageResponseDto(UUID.randomUUID(), dmId, workspaceId, userId, UUID.randomUUID(),
                "Hello", MessageTypeEnum.TEXT, false, now, now)
        );

        when(getDmMessagesCommand.execute(any())).thenReturn(expected);

        ResponseEntity<List<DmMessageResponseDto>> response = controller.listMessages(userId, dmId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(getDmMessagesCommand).execute(new GetDmMessagesInput(dmId, userId));
    }

    @Test
    void editMessageExecutesCommandAndReturnsOkResponse() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");
        DmMessageResponseDto expected = new DmMessageResponseDto(
            messageId, dmId, workspaceId, userId, UUID.randomUUID(),
            "Edited", MessageTypeEnum.TEXT, true, now, now
        );

        when(editDmMessageCommand.execute(any())).thenReturn(expected);

        ResponseEntity<DmMessageResponseDto> response = controller.editMessage(userId, dmId, messageId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(editDmMessageCommand).execute(new EditDmMessageInput(dmId, messageId, userId, request));
    }

    @Test
    void deleteMessageExecutesCommandAndReturnsOkResponse() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DmMessageResponseDto expected = new DmMessageResponseDto(
            messageId, dmId, workspaceId, userId, UUID.randomUUID(),
            "Hello", MessageTypeEnum.TEXT, false, now, now
        );

        when(deleteDmMessageCommand.execute(any())).thenReturn(expected);

        ResponseEntity<DmMessageResponseDto> response = controller.deleteMessage(userId, dmId, messageId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(deleteDmMessageCommand).execute(new DeleteDmMessageInput(dmId, messageId, userId));
    }
}
