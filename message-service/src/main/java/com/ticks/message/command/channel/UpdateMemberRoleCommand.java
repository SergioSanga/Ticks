package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.UpdateMemberRoleInput;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.constants.ChannelRoleEnum;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public final class UpdateMemberRoleCommand extends CommandExecutor<UpdateMemberRoleInput, ChannelMemberResponseDto> {

    private final ChannelService channelService;

    private final MessageManager messageManager;

    public UpdateMemberRoleCommand(ChannelService channelService, MessageManager messageManager) {
        this.channelService = channelService;
        this.messageManager = messageManager;
    }

    @Override
    protected void preExecute(UpdateMemberRoleInput input) {
        ChannelRoleEnum requesterRole = channelService.getMemberChannelRole(input.workspaceId(), input.channelId(), input.userId());
        if (requesterRole != ChannelRoleEnum.OWNER) {
            throw new ForbiddenChannelOperationException(messageManager.getMessage("error.channel.role.forbidden"));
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
