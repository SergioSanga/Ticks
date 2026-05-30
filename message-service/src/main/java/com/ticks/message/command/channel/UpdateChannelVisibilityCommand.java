package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.request.ChannelVisibilityRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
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
public class UpdateChannelVisibilityCommand extends AbstractCommand {

    private final ChannelService channelService;

    private final ChannelMapper channelMapper;

    private UUID workspaceId;

    private UUID channelId;

    private UUID userId;

    private String workspaceRole;

    private ChannelVisibilityRequestDto input;

    private ChannelResponseDto response;

    public UpdateChannelVisibilityCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    public void setInput(UUID workspaceId,
                         UUID channelId,
                         UUID userId,
                         String workspaceRole,
                         ChannelVisibilityRequestDto input) {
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
    protected void preExecute() {
        log.info("Updating channel visibility for {} in workspace {}", channelId, workspaceId);
        if (!canEdit(workspaceRole)) {
            log.warn("User {} attempted to update visibility for channel {} in workspace {} without sufficient role", userId, channelId, workspaceId);
            throw new ForbiddenChannelOperationException("User does not have permission to edit this channel");
        }
    }

    @Override
    protected void onExecute() {
        Channel channel = channelService.get(workspaceId, channelId);
        channel.setType(input.visibility());
        response = channelMapper.toResponse(channelService.update(workspaceId, channelId, channel));
    }

    @Override
    protected void postExecute() {
        log.info("Channel visibility updated for {} in workspace {}", channelId, workspaceId);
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
