package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UpdateChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID channelId;

    private UUID userId;

    private String workspaceRole;

    private ChannelUpdateRequestDto input;

    private ChannelResponseDto response;

    public UpdateChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    public void setInput(UUID workspaceId,
                         UUID channelId,
                         UUID userId,
                         String workspaceRole,
                         ChannelUpdateRequestDto input) {
        this.workspaceId = workspaceId;
        this.channelId = channelId;
        this.userId = userId;
        this.workspaceRole = workspaceRole;
        this.input = input;
    }

    public ChannelResponseDto getResponse() {
        return response;
    }

    @Override
    protected void onExecute() {
        response = channelService.update(workspaceId, channelId, userId, workspaceRole, input);
    }
}
