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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetAllChannelsCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    private GetAllChannelsCommand command;

    @BeforeEach
    void setUp() {
        command = new GetAllChannelsCommand(channelService, channelMapper);
    }

    @Test
    void executeDelegatesGetAllToChannelServiceAndStoresResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        Channel channel = new Channel();
        channel.setId(UUID.randomUUID());
        channel.setWorkspaceId(workspaceId);
        channel.setName("Engineering");
        channel.setDescription("Team coordination");
        channel.setType(Channel.ChannelType.PUBLIC);
        channel.setCreatedBy(creatorId);
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                channel.getId(),
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC,
                creatorId,
                createdAt,
                createdAt
        );

        when(channelService.getAllVisible(workspaceId, creatorId)).thenReturn(List.of(channel));
        when(channelMapper.toResponse(List.of(channel))).thenReturn(List.of(serviceResponse));

        command.setInput(workspaceId, creatorId);
        command.execute();

        assertThat(command.getResponse()).containsExactly(serviceResponse);
        verify(channelService).getAllVisible(workspaceId, creatorId);
        verify(channelMapper).toResponse(List.of(channel));
    }
}
