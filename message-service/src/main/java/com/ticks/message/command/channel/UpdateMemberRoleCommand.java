package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.UpdateMemberRoleInput;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.enums.ChannelRole;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

@Service
public final class UpdateMemberRoleCommand extends AbstractCommand<UpdateMemberRoleInput, ChannelMemberResponseDto> {

    private final ChannelService channelService;

    public UpdateMemberRoleCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected ChannelMemberResponseDto onExecute(UpdateMemberRoleInput input) {
        ChannelRole requesterRole = channelService.getMemberChannelRole(input.workspaceId(), input.channelId(), input.userId());

        if (requesterRole != ChannelRole.OWNER) {
            throw new ForbiddenChannelOperationException("Only channel owners can assign roles");
        }

        return channelService.updateMemberRole(input.workspaceId(), input.channelId(), input.targetUserId(), input.request().role());
    }
}
