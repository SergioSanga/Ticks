package com.ticks.message.controller;

import com.ticks.message.command.channel.CreateChannelCommand;
import com.ticks.message.command.channel.DeleteChannelCommand;
import com.ticks.message.command.channel.GetAllChannelsCommand;
import com.ticks.message.command.channel.GetChannelCommand;
import com.ticks.message.command.channel.JoinChannelCommand;
import com.ticks.message.command.channel.LeaveChannelCommand;
import com.ticks.message.command.channel.PatchChannelCommand;
import com.ticks.message.command.channel.UpdateChannelVisibilityCommand;
import com.ticks.message.command.channel.UpdateChannelCommand;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.ChannelPatchRequestDto;
import com.ticks.message.dto.request.ChannelVisibilityRequestDto;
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
import java.util.List;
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

    @Mock
    private GetAllChannelsCommand getAllChannelsCommand;

    @Mock
    private PatchChannelCommand patchChannelCommand;

    @Mock
    private UpdateChannelVisibilityCommand updateChannelVisibilityCommand;

    @Mock
    private JoinChannelCommand joinChannelCommand;

    @Mock
    private LeaveChannelCommand leaveChannelCommand;

    private ChannelController controller;

    @BeforeEach
    void setUp() {
        controller = new ChannelController(
                createChannelCommand,
                updateChannelCommand,
                deleteChannelCommand,
                getChannelCommand,
                getAllChannelsCommand,
                patchChannelCommand,
                updateChannelVisibilityCommand,
                joinChannelCommand,
                leaveChannelCommand
        );
    }

    @Test
    void getAllExecutesCommandAndReturnsOkResponse() {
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

        when(getAllChannelsCommand.getResponse()).thenReturn(List.of(commandResponse));

        ResponseEntity<List<ChannelResponseDto>> response = controller.getAll(workspaceId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(commandResponse);
        verify(getAllChannelsCommand).setInput(workspaceId, userId);
        verify(getAllChannelsCommand).execute();
        verify(getAllChannelsCommand).getResponse();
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
        verify(getChannelCommand).setInput(workspaceId, channelId, userId);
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
    void patchExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        ChannelPatchRequestDto request = new ChannelPatchRequestDto(
                "Product",
                null,
                Channel.ChannelType.PRIVATE
        );
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Product",
                "Team coordination",
                Channel.ChannelType.PRIVATE,
                userId,
                updatedAt,
                updatedAt
        );

        when(patchChannelCommand.getResponse()).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.patch(
                workspaceId,
                userId,
                "ADMIN",
                channelId,
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(patchChannelCommand).setInput(workspaceId, channelId, userId, "ADMIN", request);
        verify(patchChannelCommand).execute();
        verify(patchChannelCommand).getResponse();
    }

    @Test
    void updateVisibilityExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        ChannelVisibilityRequestDto request = new ChannelVisibilityRequestDto(Channel.ChannelType.PRIVATE);
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Product",
                "Team coordination",
                Channel.ChannelType.PRIVATE,
                userId,
                updatedAt,
                updatedAt
        );

        when(updateChannelVisibilityCommand.getResponse()).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.updateVisibility(
                workspaceId,
                userId,
                "ADMIN",
                channelId,
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(updateChannelVisibilityCommand).setInput(workspaceId, channelId, userId, "ADMIN", request);
        verify(updateChannelVisibilityCommand).execute();
        verify(updateChannelVisibilityCommand).getResponse();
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

    @Test
    void joinExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "engineering",
                null,
                Channel.ChannelType.PUBLIC,
                creatorId,
                now,
                now
        );

        when(joinChannelCommand.getResponse()).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.join(workspaceId, userId, channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(joinChannelCommand).setInput(workspaceId, channelId, userId);
        verify(joinChannelCommand).execute();
        verify(joinChannelCommand).getResponse();
    }

    @Test
    void leaveExecutesCommandAndReturnsNoContentResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.leave(workspaceId, userId, channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        verify(leaveChannelCommand).setInput(workspaceId, channelId, userId);
        verify(leaveChannelCommand).execute();
    }
}
