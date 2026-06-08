package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.LeaveChannelInput;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.CannotLeaveDefaultChannelException;
import com.ticks.message.exception.NotChannelMemberException;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

@Service
public final class LeaveChannelCommand extends AbstractCommand<LeaveChannelInput, Void> {

    private final ChannelService channelService;

    public LeaveChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected Void onExecute(LeaveChannelInput input) {
        ChannelDto dto = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());
        if (ApiRoutes.DEFAULT_CHANNEL_NAME.equalsIgnoreCase(dto.name())) {
            throw new CannotLeaveDefaultChannelException("Cannot leave the default channel");
        }
        if (!dto.memberUserIds().contains(input.userId())) {
            throw new NotChannelMemberException("User is not a member of this channel");
        }
        channelService.removeChannelMember(input.workspaceId(), input.channelId(), input.userId());
        return null;
    }
}
