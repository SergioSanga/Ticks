package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.UpdateMemberRoleInput;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.constants.ChannelRoleEnum;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public final class UpdateMemberRoleCommand extends CommandExecutor<UpdateMemberRoleInput, ChannelMemberResponseDto> {

    private final ChannelService channelService;

    public UpdateMemberRoleCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected void preExecute(UpdateMemberRoleInput input) {
        ChannelRoleEnum requesterRole = channelService.getMemberChannelRole(input.workspaceId(), input.channelId(), input.userId());
        if (requesterRole != ChannelRoleEnum.OWNER) {
            throw new ForbiddenChannelOperationException("Only channel owners can assign roles");
        }
        log.info("Updating member role for target {} in channel {}", input.targetUserId(), input.channelId());
    }

    @Override
    protected ChannelMemberResponseDto onExecute(UpdateMemberRoleInput input) {
        return channelService.updateMemberRole(input.workspaceId(), input.channelId(), input.targetUserId(), input.request().role());
    }

    @Override
    protected void postExecute(ChannelMemberResponseDto output) {
        log.info("Member role updated for user {}", output.userId());
    }
}
