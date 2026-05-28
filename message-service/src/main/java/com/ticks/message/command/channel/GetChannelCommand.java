package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID channelId;

    private ChannelResponseDto response;

    public GetChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    public void setInput(UUID workspaceId, UUID channelId) {
        this.workspaceId = workspaceId;
        this.channelId = channelId;
    }

    public ChannelResponseDto getResponse() {
        return response;
    }

    @Override
    protected void onExecute() {
        response = channelService.get(workspaceId, channelId);
    }
}
