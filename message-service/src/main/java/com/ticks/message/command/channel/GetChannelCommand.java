package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetChannelInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public final class GetChannelCommand extends CommandExecutor<GetChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public GetChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected void preExecute(GetChannelInput input) {
        log.info("Getting channel {} in workspace {}", input.channelId(), input.workspaceId());
    }

    @Override
    protected ChannelResponseDto onExecute(GetChannelInput input) {
        return channelMapper.toResponseFromDto(channelService.getVisible(input.workspaceId(), input.channelId(), input.userId()));
    }

    @Override
    protected void postExecute(ChannelResponseDto output) {
        log.info("Channel {} retrieved", output.id());
    }
}
