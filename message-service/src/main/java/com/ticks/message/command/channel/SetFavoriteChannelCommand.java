package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SetFavoriteChannelInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public final class SetFavoriteChannelCommand extends CommandExecutor<SetFavoriteChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public SetFavoriteChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected void preExecute(SetFavoriteChannelInput input) {
        log.info("Setting favorite={} for channel {} / user {}", input.favorite(), input.channelId(), input.userId());
    }

    @Override
    protected ChannelResponseDto onExecute(SetFavoriteChannelInput input) {
        channelService.setFavorite(input.workspaceId(), input.channelId(), input.userId(), input.favorite());
        ChannelDto channel = channelService.getVisible(input.workspaceId(), input.channelId(), input.userId());
        return channelMapper.toResponseFromDto(channel);
    }

    @Override
    protected void postExecute(ChannelResponseDto output) {
        log.info("Favorite set for channel {}", output.id());
    }
}
