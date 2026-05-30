package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.request.ChannelPatchRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.enums.WorkspaceRole;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@Slf4j
public class PatchChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private final ChannelMapper channelMapper;

    private UUID workspaceId;

    private UUID channelId;

    private UUID userId;

    private String workspaceRole;

    private ChannelPatchRequestDto input;

    private ChannelResponseDto response;

    public PatchChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    public void setInput(UUID workspaceId,
                         UUID channelId,
                         UUID userId,
                         String workspaceRole,
                         ChannelPatchRequestDto input) {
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
        log.info("Patching channel {} in workspace {}", channelId, workspaceId);
        if (!canEdit(workspaceRole)) {
            log.warn("User {} attempted to patch channel {} in workspace {} without sufficient role", userId, channelId, workspaceId);
            throw new ForbiddenChannelOperationException("User does not have permission to edit this channel");
        }
    }

    @Override
    protected void onExecute() {
        if (!hasPatchFields(input)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one field must be provided");
        }

        Channel channel = channelService.get(workspaceId, channelId);
        applyPatch(channel, input);
        response = channelMapper.toResponse(channelService.update(workspaceId, channelId, channel));
    }

    @Override
    protected void postExecute() {
        log.info("Channel {} patched in workspace {}", channelId, workspaceId);
    }

    protected void applyPatch(Channel channel, ChannelPatchRequestDto input) {
        if (input.name() != null) {
            String channelName = input.name().trim();
            if (channelName.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Channel name cannot be blank");
            }

            channel.setName(channelName);
        }

        if (input.description() != null) {
            channel.setDescription(input.description());
        }

        if (input.visibility() != null) {
            channel.setType(input.visibility());
        }
    }

    private boolean hasPatchFields(ChannelPatchRequestDto input) {
        return input.name() != null
                || input.description() != null
                || input.visibility() != null;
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
