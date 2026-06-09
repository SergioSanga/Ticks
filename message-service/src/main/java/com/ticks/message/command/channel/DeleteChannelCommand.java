package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.DeleteChannelInput;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.enums.WorkspaceRole;
import com.ticks.message.exception.CannotLeaveDefaultChannelException;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

@Service
public final class DeleteChannelCommand extends AbstractCommand<DeleteChannelInput, Void> {

    private final ChannelService channelService;

    public DeleteChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected Void onExecute(DeleteChannelInput input) {
        if (!canEdit(input.workspaceRole())) {
            throw new ForbiddenChannelOperationException("User does not have permission to delete this channel");
        }
        ChannelDto dto = channelService.get(input.workspaceId(), input.channelId());
        if (ApiRoutes.DEFAULT_CHANNEL_NAME.equalsIgnoreCase(dto.name())) {
            throw new CannotLeaveDefaultChannelException("Cannot delete the default channel");
        }
        channelService.delete(input.workspaceId(), input.channelId());
        return null;
    }

    private boolean canEdit(String workspaceRole) {
        if (workspaceRole == null || workspaceRole.isBlank()) {
            return false;
        }
        WorkspaceRole role = WorkspaceRole.valueOf(workspaceRole.trim().toUpperCase());
        return role == WorkspaceRole.OWNER || role == WorkspaceRole.ADMIN;
    }
}
