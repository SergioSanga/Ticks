package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.DeleteChannelInput;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.CannotLeaveDefaultChannelException;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public final class DeleteChannelCommand extends CommandExecutor<DeleteChannelInput, Void> {

    private final ChannelService channelService;

    private final MessageManager messageManager;

    public DeleteChannelCommand(ChannelService channelService, MessageManager messageManager) {
        this.channelService = channelService;
        this.messageManager = messageManager;
    }

    @Override
    protected void preExecute(DeleteChannelInput input) {
        if (!channelService.canEditWorkspace(input.workspaceRole())) {
            throw new ForbiddenChannelOperationException(messageManager.getMessage("error.channel.delete.forbidden"));
        }
        ChannelDto dto = channelService.get(input.workspaceId(), input.channelId());
        if (ApiRoutes.DEFAULT_CHANNEL_NAME.equalsIgnoreCase(dto.name())) {
            throw new CannotLeaveDefaultChannelException(messageManager.getMessage("error.channel.cannotDeleteDefault"));
        }
        log.info("Deleting channel {} in workspace {}", input.channelId(), input.workspaceId());
    }

    @Override
    protected Void onExecute(DeleteChannelInput input) {
        channelService.delete(input.workspaceId(), input.channelId());
        return null;
    }

    @Override
    protected void postExecute(Void output) {
        log.info("Delete completed");
    }
}
