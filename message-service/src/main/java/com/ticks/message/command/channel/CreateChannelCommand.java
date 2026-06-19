package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.CreateChannelInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@Slf4j
public final class CreateChannelCommand extends CommandExecutor<CreateChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public CreateChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected void preExecute(CreateChannelInput input) {
        log.info("Creating channel in workspace {}", input.workspaceId());
    }

    @Override
    protected ChannelResponseDto onExecute(CreateChannelInput input) {
        return channelMapper.toResponseFromDto(
                channelService.create(composeChannelDto(input))
        );
    }

    @Override
    protected void postExecute(ChannelResponseDto output) {
        log.info("Created channel {} (id={})", output.name(), output.id());
    }

    private ChannelDto composeChannelDto(CreateChannelInput input) {
        return new ChannelDto(
                null,
                input.workspaceId(),
                input.request().name().trim(),
                input.request().description(),
                input.request().visibility(),
                input.creatorId(),
                null,
                null,
                Set.of(input.creatorId())
        );
    }
}
