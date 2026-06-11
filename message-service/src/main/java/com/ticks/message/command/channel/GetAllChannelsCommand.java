package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.GetAllChannelsInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public final class GetAllChannelsCommand extends AbstractCommand<GetAllChannelsInput, List<ChannelResponseDto>> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public GetAllChannelsCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected void preExecute(GetAllChannelsInput input) {
        log.info("Listing visible channels for workspace {}", input.workspaceId());
    }

    @Override
    protected List<ChannelResponseDto> onExecute(GetAllChannelsInput input) {
        return channelMapper.toResponseFromDto(channelService.getAllVisible(input.workspaceId(), input.userId()));
    }

    @Override
    protected void postExecute(List<ChannelResponseDto> output) {
        log.info("Found {} visible channels", output.size());
    }
}
