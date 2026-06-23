package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.UpdateChannelVisibilityInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public final class UpdateChannelVisibilityCommand extends CommandExecutor<UpdateChannelVisibilityInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public UpdateChannelVisibilityCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected void preExecute(UpdateChannelVisibilityInput input) {
        String workspaceRole = channelService.getWorkspaceMemberRole(input.workspaceId(), input.userId());
        if (!channelService.canEditWorkspace(workspaceRole)) {
            throw new ForbiddenException("error.channel.edit.forbidden");
        }
        log.info("Updating visibility for channel {} in workspace {}", input.channelId(), input.workspaceId());
    }

    @Override
    protected ChannelResponseDto onExecute(UpdateChannelVisibilityInput input) {
        return channelMapper.toResponseFromDto(
                channelService.update(input.workspaceId(), input.channelId(), composeChannelDto(input))
        );
    }

    @Override
    protected void postExecute(ChannelResponseDto output) {
        log.info("Channel {} visibility updated", output.id());
    }

    private ChannelDto composeChannelDto(UpdateChannelVisibilityInput input) {
        ChannelDto current = channelService.get(input.workspaceId(), input.channelId());
        return new ChannelDto(
                current.id(),
                current.workspaceId(),
                current.name(),
                current.description(),
                input.request().visibility(),
                current.createdBy(),
                current.createdAt(),
                current.updatedAt(),
                current.memberUserIds()
        );
    }
}
