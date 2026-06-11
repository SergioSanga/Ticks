package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetChannelMembersInput;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public final class GetChannelMembersCommand extends CommandExecutor<GetChannelMembersInput, List<ChannelMemberResponseDto>> {

    private final ChannelService channelService;

    public GetChannelMembersCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    protected void preExecute(GetChannelMembersInput input) {
        log.info("Listing members for channel {} in workspace {}", input.channelId(), input.workspaceId());
    }

    @Override
    protected List<ChannelMemberResponseDto> onExecute(GetChannelMembersInput input) {
        return channelService.getChannelMembers(input.workspaceId(), input.channelId(), input.userId());
    }

    @Override
    protected void postExecute(List<ChannelMemberResponseDto> output) {
        log.info("Found {} members", output.size());
    }
}
