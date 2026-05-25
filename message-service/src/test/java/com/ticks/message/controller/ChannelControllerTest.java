package com.ticks.message.controller;

import com.ticks.message.command.channel.CreateChannelCommand;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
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

    private ChannelController controller;

    @BeforeEach
    void setUp() {
        controller = new ChannelController(createChannelCommand);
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
}
