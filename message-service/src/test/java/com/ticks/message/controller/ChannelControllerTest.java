package com.ticks.message.controller;

import com.ticks.message.command.channel.CreateChannelCommand;
import com.ticks.message.command.channel.DeleteChannelCommand;
import com.ticks.message.command.channel.GetChannelCommand;
import com.ticks.message.command.channel.UpdateChannelCommand;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChannelControllerTest {

    @Mock
    private CreateChannelCommand createChannelCommand;

    @Mock
    private UpdateChannelCommand updateChannelCommand;

    @Mock
    private DeleteChannelCommand deleteChannelCommand;

    @Mock
    private GetChannelCommand getChannelCommand;

    private ChannelController controller;

    @BeforeEach
    void setUp() {
        controller = new ChannelController(
                createChannelCommand,
                updateChannelCommand,
                deleteChannelCommand,
                getChannelCommand
        );
    }

    @Test
    void getExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC,
                creatorId,
                createdAt,
                createdAt
        );

        when(getChannelCommand.getResponse()).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.get(workspaceId, userId, channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(getChannelCommand).setInput(workspaceId, channelId);
        verify(getChannelCommand).execute();
        verify(getChannelCommand).getResponse();
    }

    @Test
    void createExecutesCommandAndReturnsCreatedResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto(
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC
        );
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC,
                creatorId,
                createdAt,
                createdAt
        );

        when(createChannelCommand.getResponse()).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.create(
                workspaceId,
                creatorId,
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).hasToString("/channels/" + channelId);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(createChannelCommand).setInput(workspaceId, creatorId, request);
        verify(createChannelCommand).execute();
        verify(createChannelCommand).getResponse();
    }

    @Test
    void updateExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        ChannelUpdateRequestDto request = new ChannelUpdateRequestDto(
                "Product",
                "Product planning",
                Channel.ChannelType.PRIVATE
        );
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Product",
                "Product planning",
                Channel.ChannelType.PRIVATE,
                userId,
                updatedAt,
                updatedAt
        );

        when(updateChannelCommand.getResponse()).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.update(
                workspaceId,
                userId,
                "ADMIN",
                channelId,
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(updateChannelCommand).setInput(workspaceId, channelId, userId, "ADMIN", request);
        verify(updateChannelCommand).execute();
        verify(updateChannelCommand).getResponse();
    }

    @Test
    void deleteExecutesCommandAndReturnsNoContentResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.delete(
                workspaceId,
                userId,
                "ADMIN",
                channelId
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        verify(deleteChannelCommand).setInput(workspaceId, channelId, userId, "ADMIN");
        verify(deleteChannelCommand).execute();
    }
}
