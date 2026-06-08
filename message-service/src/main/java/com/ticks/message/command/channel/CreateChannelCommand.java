package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.CreateChannelInput;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.entity.ChannelMember;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

@Service
public final class CreateChannelCommand extends AbstractCommand<CreateChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public CreateChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected ChannelResponseDto onExecute(CreateChannelInput input) {
        return channelMapper.toResponse(channelService.create(composeChannel(input)));
    }

    private Channel composeChannel(CreateChannelInput input) {
        String channelName = input.request().name().trim();

        Channel channel = new Channel();
        channel.setWorkspaceId(input.workspaceId());
        channel.setName(channelName);
        channel.setDescription(input.request().description());
        channel.setType(input.request().visibility());
        channel.setCreatedBy(input.creatorId());

        ChannelMember creatorMember = new ChannelMember();
        creatorMember.setChannel(channel);
        creatorMember.setUserId(input.creatorId());
        channel.getMembers().add(creatorMember);

        return channel;
    }
}
