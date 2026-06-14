package com.ticks.message.command.channel;

import com.ticks.message.command.input.GetChannelInput;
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
import java.util.Set;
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
    void executeDelegatesGetToChannelServiceAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelDto channelDto = new ChannelDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, creatorId, createdAt, createdAt, Set.of()
        );
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, creatorId, createdAt, createdAt
        );

        when(channelService.getVisible(workspaceId, channelId, creatorId)).thenReturn(channelDto);
        when(channelMapper.toResponseFromDto(channelDto)).thenReturn(serviceResponse);

        ChannelResponseDto result = command.execute(new GetChannelInput(workspaceId, channelId, creatorId));

        assertThat(result).isSameAs(serviceResponse);
        verify(channelService).getVisible(workspaceId, channelId, creatorId);
        verify(channelMapper).toResponseFromDto(channelDto);
    }
}
