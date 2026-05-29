package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.entity.Channel;
import com.ticks.message.enums.WorkspaceRole;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class DeleteChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID channelId;

    private UUID userId;

    private String workspaceRole;

    private final ChannelMapper channelMapper;

    public DeleteChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    public void setInput(UUID workspaceId, UUID channelId, UUID userId, String workspaceRole) {
        this.workspaceId = workspaceId;
        this.channelId = channelId;
        this.userId = userId;
        this.workspaceRole = workspaceRole;
    }

    @Override
    protected void preExecute() {
        log.info("Deleting channel {} in workspace {}", channelId, workspaceId);
    }
    @Override
    protected void onExecute() {
        Channel channel = channelService.get(workspaceId, channelId);

        if (!canEdit(workspaceRole)) {
            log.warn("User {} attempted to delete channel {} in workspace {} without sufficient role", userId, channelId, workspaceId);
            throw new ForbiddenChannelOperationException("User does not have permission to delete this channel");
        }

        channel.setIsRemoved(true);

        channelService.delete(channel);
    }

    @Override
    protected void postExecute() {
        log.info("Channel {} soft-deleted in workspace {}", channelId, workspaceId);
    }

    private boolean canEdit(String workspaceRole) {
        if (workspaceRole == null || workspaceRole.isBlank()) {
            return false;
        }

        WorkspaceRole role = WorkspaceRole.valueOf(
                workspaceRole.trim().toUpperCase()
        );

        return role == WorkspaceRole.ADMIN
                || role == WorkspaceRole.WORKSPACE_ADMIN
                || role == WorkspaceRole.OWNER;
    }
}
