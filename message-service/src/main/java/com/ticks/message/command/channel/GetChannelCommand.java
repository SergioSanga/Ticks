package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class GetChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID channelId;

    private UUID userId;

    private ChannelResponseDto response;

    private final ChannelMapper channelMapper;

    public GetChannelCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    public void setInput(UUID workspaceId, UUID channelId, UUID userId) {
        this.workspaceId = workspaceId;
        this.channelId = channelId;
        this.userId = userId;
    }

    public ChannelResponseDto getResponse() {
        return response;
    }

    @Override
    protected void preExecute() {
        log.info("Getting channel with id {} in workspace {}", channelId, workspaceId);
    }

    @Override
    protected void onExecute() {
        response = channelMapper.toResponse(channelService.getVisible(workspaceId, channelId, userId));
    }

    @Override
    protected void postExecute() {
        log.info("Channel {} retrieved in workspace {}", response.id(), workspaceId);
    }
}
