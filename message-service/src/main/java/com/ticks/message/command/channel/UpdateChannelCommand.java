package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.UpdateChannelInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.enums.WorkspaceRole;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

@Service
public final class UpdateChannelCommand extends AbstractCommand<UpdateChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public UpdateChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected ChannelResponseDto onExecute(UpdateChannelInput input) {
        if (!canEdit(input.workspaceRole())) {
            throw new ForbiddenChannelOperationException("User does not have permission to edit this channel");
        }
        return channelMapper.toResponse(channelService.update(input.workspaceId(), input.channelId(), composeChannelUpdate(input)));
    }

    private Channel composeChannelUpdate(UpdateChannelInput input) {
        Channel channel = channelService.get(input.workspaceId(), input.channelId());
        channel.setName(input.request().name().trim());
        channel.setDescription(input.request().description());
        channel.setType(input.request().visibility());
        return channel;
    }

    private boolean canEdit(String workspaceRole) {
        if (workspaceRole == null || workspaceRole.isBlank()) {
            return false;
        }
        WorkspaceRole role = WorkspaceRole.valueOf(workspaceRole.trim().toUpperCase());
        return role == WorkspaceRole.OWNER || role == WorkspaceRole.ADMIN;
    }
}
