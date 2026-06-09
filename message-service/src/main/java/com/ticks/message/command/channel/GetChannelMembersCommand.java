package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.GetChannelMembersInput;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public final class GetChannelMembersCommand extends AbstractCommand<GetChannelMembersInput, List<ChannelMemberResponseDto>> {

    private final ChannelService channelService;

    public GetChannelMembersCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected List<ChannelMemberResponseDto> onExecute(GetChannelMembersInput input) {
        return channelService.getChannelMembers(input.workspaceId(), input.channelId(), input.userId());
    }
}
