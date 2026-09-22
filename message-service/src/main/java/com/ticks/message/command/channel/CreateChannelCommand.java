package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.CreateChannelInput;
import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@Slf4j
public class CreateChannelCommand extends CommandExecutor<CreateChannelInput, ChannelResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public CreateChannelCommand(ChannelService channelService, ChannelMapper channelMapper,
                                RealtimeEventPublisher realtimeEventPublisher) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    @Override
    protected void preExecute(CreateChannelInput input) {
        log.info("Creating channel in workspace {}", input.workspaceId());
    }

    @Override
    protected ChannelResponseDto onExecute(CreateChannelInput input) {
        ChannelResponseDto response = channelMapper.toResponseFromDto(
                channelService.create(composeChannelDto(input))
        );

        if (response.visibility() == ChannelVisibilityEnum.PUBLIC) {
            RealtimeEvent<Object> event = RealtimeEvent.now(
                    RealtimeEventTypeEnum.CHANNEL_CREATED,
                    response.workspaceId().toString(),
                    response.id().toString(),
                    response
            );

            realtimeEventPublisher.publishToWorkspace(
                    WebSocketRoutes.TOPIC_WORKSPACES + response.workspaceId(), event);
        }

        return response;
    }

    @Override
    protected void postExecute(ChannelResponseDto output) {
        log.info("Created channel {} (id={})", output.name(), output.id());
    }

    private ChannelDto composeChannelDto(CreateChannelInput input) {
        return new ChannelDto(
                null,
                input.workspaceId(),
                input.request().name().trim(),
                input.request().description(),
                input.request().visibility(),
                input.creatorId(),
                null,
                null,
                Set.of(input.creatorId())
        );
    }
}
