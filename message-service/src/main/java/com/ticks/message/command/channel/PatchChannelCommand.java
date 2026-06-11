package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.PatchChannelInput;
import com.ticks.message.dto.request.ChannelPatchRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Slf4j
public final class PatchChannelCommand extends CommandExecutor<PatchChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public PatchChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected void preExecute(PatchChannelInput input) {
        if (!channelService.canEditWorkspace(input.workspaceRole())) {
            throw new ForbiddenChannelOperationException("User does not have permission to edit this channel");
        }
        if (!hasPatchFields(input.request())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one field must be provided");
        }
        log.info("Patching channel {} in workspace {}", input.channelId(), input.workspaceId());
    }

    @Override
    protected ChannelResponseDto onExecute(PatchChannelInput input) {
        return channelMapper.toResponseFromDto(
                channelService.update(input.workspaceId(), input.channelId(), applyPatch(input))
        );
    }

    @Override
    protected void postExecute(ChannelResponseDto output) {
        log.info("Channel {} patched", output.id());
    }

    private ChannelDto applyPatch(PatchChannelInput input) {
        ChannelDto current = channelService.get(input.workspaceId(), input.channelId());
        ChannelPatchRequestDto patch = input.request();

        return new ChannelDto(
                current.id(),
                current.workspaceId(),
                patch.name() != null ? patch.name().trim() : current.name(),
                patch.description() != null ? patch.description() : current.description(),
                patch.visibility() != null ? patch.visibility() : current.type(),
                current.createdBy(),
                current.createdAt(),
                current.updatedAt(),
                current.memberUserIds()
        );
    }

    private boolean hasPatchFields(ChannelPatchRequestDto patch) {
        return patch.name() != null || patch.description() != null || patch.visibility() != null;
    }
}
