package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.JoinChannelInput;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.AlreadyChannelMemberException;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public final class JoinChannelCommand extends CommandExecutor<JoinChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;

    private final MessageManager messageManager;

    public JoinChannelCommand(ChannelService channelService, MessageManager messageManager) {
        this.channelService = channelService;
        this.messageManager = messageManager;
    }

    @Override
    protected void preExecute(JoinChannelInput input) {
        ChannelDto dto = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());
        if (dto.type() != ChannelTypeEnum.PUBLIC) {
            throw new ForbiddenChannelOperationException(messageManager.getMessage("error.channel.publicOnly"));
        }
        if (dto.memberUserIds().contains(input.userId())) {
            throw new AlreadyChannelMemberException(messageManager.getMessage("error.channel.alreadyMember"));
        }
        log.info("User {} joining channel {}", input.userId(), input.channelId());
    }

    @Override
    protected ChannelResponseDto onExecute(JoinChannelInput input) {
        return channelService.addChannelMember(input.workspaceId(), input.channelId(), input.userId());
    }

    @Override
    protected void postExecute(ChannelResponseDto output) {
        log.info("User joined channel {}", output.id());
    }
}
