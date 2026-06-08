package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.UpdateChannelVisibilityInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.enums.WorkspaceRole;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

@Service
public final class UpdateChannelVisibilityCommand extends AbstractCommand<UpdateChannelVisibilityInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public UpdateChannelVisibilityCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected ChannelResponseDto onExecute(UpdateChannelVisibilityInput input) {
        if (!canEdit(input.workspaceRole())) {
            throw new ForbiddenChannelOperationException("User does not have permission to edit this channel");
        }
        return channelMapper.toResponseFromDto(
                channelService.update(input.workspaceId(), input.channelId(), composeChannelDto(input))
        );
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

    private boolean canEdit(String workspaceRole) {
        if (workspaceRole == null || workspaceRole.isBlank()) {
            return false;
        }
        WorkspaceRole role = WorkspaceRole.valueOf(workspaceRole.trim().toUpperCase());
        return role == WorkspaceRole.OWNER || role == WorkspaceRole.ADMIN;
    }
}
