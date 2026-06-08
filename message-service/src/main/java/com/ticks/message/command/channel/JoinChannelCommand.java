package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.JoinChannelInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.exception.AlreadyChannelMemberException;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

@Service
public final class JoinChannelCommand extends AbstractCommand<JoinChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;

    public JoinChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected ChannelResponseDto onExecute(JoinChannelInput input) {
        ChannelDto dto = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());
        if (dto.type() != Channel.ChannelType.PUBLIC) {
            throw new ForbiddenChannelOperationException("Only public channels can be joined directly");
        }
        if (dto.memberUserIds().contains(input.userId())) {
            throw new AlreadyChannelMemberException("User is already a member of this channel");
        }
        return channelService.addChannelMember(input.workspaceId(), input.channelId(), input.userId());
    }
}
