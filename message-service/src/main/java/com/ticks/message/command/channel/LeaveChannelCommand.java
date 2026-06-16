package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.LeaveChannelInput;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.constants.ChannelRoleEnum;
import com.ticks.message.exception.CannotLeaveChannelException;
import com.ticks.message.exception.CannotLeaveDefaultChannelException;
import com.ticks.message.exception.NotChannelMemberException;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public final class LeaveChannelCommand extends CommandExecutor<LeaveChannelInput, Void> {

    private final ChannelService channelService;

    private final MessageManager messageManager;

    public LeaveChannelCommand(ChannelService channelService, MessageManager messageManager) {
        this.channelService = channelService;
        this.messageManager = messageManager;
    }

    @Override
    protected void preExecute(LeaveChannelInput input) {
        ChannelDto dto = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());
        if (ApiRoutes.DEFAULT_CHANNEL_NAME.equalsIgnoreCase(dto.name())) {
            throw new CannotLeaveDefaultChannelException(messageManager.getMessage("error.channel.cannotLeaveDefault"));
        }
        if (!dto.memberUserIds().contains(input.userId())) {
            throw new NotChannelMemberException(messageManager.getMessage("error.channel.notMember"));
        }
        log.info("User {} leaving channel {} in workspace {}", input.userId(), input.channelId(), input.workspaceId());
    }

    @Override
    protected Void onExecute(LeaveChannelInput input) {
        ChannelRoleEnum role = channelService.getMemberChannelRole(input.workspaceId(), input.channelId(), input.userId());
        if (role == ChannelRoleEnum.OWNER) {
            long ownerCount = channelService.countChannelOwners(input.workspaceId(), input.channelId());
            if (ownerCount <= 1) {
                UUID newOwnerId = input.request() != null ? input.request().newOwnerId() : null;
                if (newOwnerId == null) {
                    throw new CannotLeaveChannelException(
                            messageManager.getMessage("error.channel.cannotLeave.onlyOwner"));
                }
                channelService.updateMemberRole(input.workspaceId(), input.channelId(), newOwnerId, ChannelRoleEnum.OWNER);
            }
        }

        channelService.removeChannelMember(input.workspaceId(), input.channelId(), input.userId());
        return null;
    }

    @Override
    protected void postExecute(Void output) {
        log.info("Leave completed");
    }
}
