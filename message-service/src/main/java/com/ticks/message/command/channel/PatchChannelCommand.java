package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.PatchChannelInput;
import com.ticks.message.dto.request.ChannelPatchRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.enums.WorkspaceRole;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public final class PatchChannelCommand extends AbstractCommand<PatchChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public PatchChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected ChannelResponseDto onExecute(PatchChannelInput input) {
        if (!canEdit(input.workspaceRole())) {
            throw new ForbiddenChannelOperationException("User does not have permission to edit this channel");
        }
        if (!hasPatchFields(input.request())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one field must be provided");
        }
        Channel channel = channelService.get(input.workspaceId(), input.channelId());
        applyPatch(channel, input.request());
        return channelMapper.toResponse(channelService.update(input.workspaceId(), input.channelId(), channel));
    }

    private void applyPatch(Channel channel, ChannelPatchRequestDto patch) {
        if (patch.name() != null) {
            String name = patch.name().trim();
            if (name.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Channel name cannot be blank");
            }
            channel.setName(name);
        }
        if (patch.description() != null) {
            channel.setDescription(patch.description());
        }
        if (patch.visibility() != null) {
            channel.setType(patch.visibility());
        }
    }

    private boolean hasPatchFields(ChannelPatchRequestDto patch) {
        return patch.name() != null || patch.description() != null || patch.visibility() != null;
    }

    private boolean canEdit(String workspaceRole) {
        if (workspaceRole == null || workspaceRole.isBlank()) {
            return false;
        }
        WorkspaceRole role = WorkspaceRole.valueOf(workspaceRole.trim().toUpperCase());
        return role == WorkspaceRole.OWNER || role == WorkspaceRole.ADMIN;
    }
}
