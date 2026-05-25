package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DeleteChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID channelId;

    private UUID userId;

    private String workspaceRole;

    public DeleteChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    public void setInput(UUID workspaceId, UUID channelId, UUID userId, String workspaceRole) {
        this.workspaceId = workspaceId;
        this.channelId = channelId;
        this.userId = userId;
        this.workspaceRole = workspaceRole;
    }

    @Override
    protected void onExecute() {
        channelService.delete(workspaceId, channelId, userId, workspaceRole);
    }
}
