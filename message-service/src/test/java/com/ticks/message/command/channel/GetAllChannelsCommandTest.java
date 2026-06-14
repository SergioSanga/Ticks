package com.ticks.message.command.channel;

import com.ticks.message.command.input.GetAllChannelsInput;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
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
import java.util.Set;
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
    void executeDelegatesGetAllToChannelServiceAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelDto channelDto = new ChannelDto(
                UUID.randomUUID(), workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, creatorId, createdAt, createdAt, Set.of()
        );
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                channelDto.id(), workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, creatorId, createdAt, createdAt
        );

        when(channelService.getAllVisible(workspaceId, creatorId)).thenReturn(List.of(channelDto));
        when(channelMapper.toResponseFromDto(List.of(channelDto))).thenReturn(List.of(serviceResponse));

        List<ChannelResponseDto> result = command.execute(new GetAllChannelsInput(workspaceId, creatorId));

        assertThat(result).containsExactly(serviceResponse);
        verify(channelService).getAllVisible(workspaceId, creatorId);
        verify(channelMapper).toResponseFromDto(List.of(channelDto));
    }
}
