package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.GetChannelInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

@Service
public final class GetChannelCommand extends AbstractCommand<GetChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public GetChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected ChannelResponseDto onExecute(GetChannelInput input) {
        return channelMapper.toResponseFromDto(channelService.getVisible(input.workspaceId(), input.channelId(), input.userId()));
    }
}
