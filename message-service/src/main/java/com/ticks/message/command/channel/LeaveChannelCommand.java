package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.LeaveChannelInput;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.constants.ConversationRoleEnum;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class LeaveChannelCommand extends CommandExecutor<LeaveChannelInput, Void> {

    private final ChannelService channelService;

    public LeaveChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected void preExecute(LeaveChannelInput input) {
        ChannelDto dto = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());
        if (ApiRoutes.DEFAULT_CHANNEL_NAME.equalsIgnoreCase(dto.name())) {
            throw new BadRequestException("error.channel.cannotLeaveDefault");
        }
        if (!dto.memberUserIds().contains(input.userId())) {
            throw new ForbiddenException("error.channel.notMember");
        }
        log.info("User {} leaving channel {} in workspace {}", input.userId(), input.channelId(), input.workspaceId());
    }

    @Override
    protected Void onExecute(LeaveChannelInput input) {
        ConversationRoleEnum role = channelService.getMemberChannelRole(input.workspaceId(), input.channelId(), input.userId());
        if (role == ConversationRoleEnum.OWNER) {
            long ownerCount = channelService.countChannelOwners(input.workspaceId(), input.channelId());
            if (ownerCount <= 1) {
                UUID newOwnerId = input.request() != null ? input.request().newOwnerId() : null;
                if (newOwnerId == null) {
                    throw new BadRequestException("error.channel.cannotLeave.onlyOwner");
                }
                channelService.updateMemberRole(input.workspaceId(), input.channelId(), newOwnerId, ConversationRoleEnum.OWNER);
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
