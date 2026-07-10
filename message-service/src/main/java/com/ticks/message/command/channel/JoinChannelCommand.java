package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.JoinChannelInput;
import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.ConflictException;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class JoinChannelCommand extends CommandExecutor<JoinChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;

    public JoinChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected void preExecute(JoinChannelInput input) {
        ChannelDto dto = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());
        if (dto.visibility() != ChannelVisibilityEnum.PUBLIC) {
            throw new ForbiddenException("error.channel.publicOnly");
        }
        if (dto.memberUserIds().contains(input.userId())) {
            throw new ConflictException("error.channel.alreadyMember");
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
