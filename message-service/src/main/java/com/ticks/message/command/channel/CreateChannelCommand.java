package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CreateChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID creatorId;

    private ChannelCreateRequestDto input;

    private ChannelResponseDto response;

    public CreateChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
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
    protected void onExecute() {
        response = channelService.create(workspaceId, creatorId, input);
    }
}
