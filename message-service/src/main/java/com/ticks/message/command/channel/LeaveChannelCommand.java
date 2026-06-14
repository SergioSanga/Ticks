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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public final class LeaveChannelCommand extends CommandExecutor<LeaveChannelInput, Void> {

    private final ChannelService channelService;

    public LeaveChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected void preExecute(LeaveChannelInput input) {
        ChannelDto dto = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());
        if (ApiRoutes.DEFAULT_CHANNEL_NAME.equalsIgnoreCase(dto.name())) {
            throw new CannotLeaveDefaultChannelException("Cannot leave the default channel");
        }
        if (!dto.memberUserIds().contains(input.userId())) {
            throw new NotChannelMemberException("User is not a member of this channel");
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
                            "Cannot leave the channel. You are the only owner. Transfer ownership to another member first.");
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
