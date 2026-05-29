package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.entity.ChannelMember;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class CreateChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID creatorId;

    private ChannelCreateRequestDto input;

    private ChannelResponseDto response;

    private final ChannelMapper channelMapper;

    public CreateChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    public void setInput(UUID workspaceId, UUID creatorId, ChannelCreateRequestDto input) {
        this.workspaceId = workspaceId;
        this.creatorId = creatorId;
        this.input = input;
    }

    public ChannelResponseDto getResponse() {
        return response;
    }

    @Override
    protected void preExecute() {
        log.info("Creating channel '{}' for workspace {}", input.name().trim(), workspaceId);
    }

    @Override
    protected void onExecute() {
        response = channelMapper.toResponse(channelService.create(composeChannel(input)));
    }

    @Override
    protected void postExecute() {
        log.info("Channel '{}' created with id {} in workspace {}", response.name(), response.id(), workspaceId);
    }

    private Channel composeChannel(ChannelCreateRequestDto input) {
        String channelName = input.name().trim();

        Channel channel = new Channel();
        channel.setWorkspaceId(workspaceId);
        channel.setName(channelName);
        channel.setDescription(input.description());
        channel.setType(input.visibility());
        channel.setCreatedBy(creatorId);

        ChannelMember creatorMember = new ChannelMember();
        creatorMember.setChannel(channel);
        creatorMember.setUserId(creatorId);
        channel.getMembers().add(creatorMember);

        return channel;
    }
}
