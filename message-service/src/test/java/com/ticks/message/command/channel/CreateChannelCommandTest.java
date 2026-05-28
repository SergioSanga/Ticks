package com.ticks.message.command.channel;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.service.ChannelService;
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
class CreateChannelCommandTest {

    @Mock
    private ChannelService channelService;

    private CreateChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new CreateChannelCommand(channelService);
    }

    @Test
    void executeDelegatesCreateToChannelServiceAndStoresResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto(
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC
        );
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                UUID.randomUUID(),
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC,
                creatorId,
                createdAt,
                createdAt
        );

        when(channelService.create(workspaceId, creatorId, request)).thenReturn(serviceResponse);

        command.setInput(workspaceId, creatorId, request);
        command.execute();

        assertThat(command.getResponse()).isSameAs(serviceResponse);
        verify(channelService).create(workspaceId, creatorId, request);
    }
}
