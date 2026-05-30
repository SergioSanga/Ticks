package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class GetAllChannelsCommand extends AbstractCommand {

    private final ChannelService channelService;

    private final ChannelMapper channelMapper;

    private UUID workspaceId;

    private UUID userId;

    private List<ChannelResponseDto> response;

    public GetAllChannelsCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    public void setInput(UUID workspaceId, UUID userId) {
        this.workspaceId = workspaceId;
        this.userId = userId;
    }

    public List<ChannelResponseDto> getResponse() {
        return response;
    }

    @Override
    protected void preExecute() {
        log.info("Getting all channels for workspace {}", workspaceId);
    }

    @Override
    protected void onExecute() {
        response = channelMapper.toResponse(channelService.getAllVisible(workspaceId, userId));
    }

    @Override
    protected void postExecute() {
        log.info("Retrieved {} channels for workspace {}", response.size(), workspaceId);
    }
}
