package com.ticks.message.command.channel;

import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.mapper.ChannelMapper;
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
class GetChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    private GetChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new GetChannelCommand(channelService, channelMapper);
    }

    @Test
    void executeDelegatesGetToChannelServiceAndStoresResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        Channel channel = new Channel();
        channel.setId(channelId);
        channel.setWorkspaceId(workspaceId);
        channel.setName("Engineering");
        channel.setDescription("Team coordination");
        channel.setType(Channel.ChannelType.PUBLIC);
        channel.setCreatedBy(creatorId);
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC,
                creatorId,
                createdAt,
                createdAt
        );

        when(channelService.getVisible(workspaceId, channelId, creatorId)).thenReturn(channel);
        when(channelMapper.toResponse(channel)).thenReturn(serviceResponse);

        command.setInput(workspaceId, channelId, creatorId);
        command.execute();

        assertThat(command.getResponse()).isSameAs(serviceResponse);
        verify(channelService).getVisible(workspaceId, channelId, creatorId);
        verify(channelMapper).toResponse(channel);
    }
}
