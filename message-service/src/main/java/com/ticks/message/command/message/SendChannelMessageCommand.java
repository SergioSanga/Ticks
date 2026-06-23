package com.ticks.message.command.message;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SendChannelMessageInput;
import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageService;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public final class SendChannelMessageCommand extends CommandExecutor<SendChannelMessageInput, MessageResponseDto> {
	
	private final MessageService messageService;
	private final RealtimeEventPublisher realtimeEventPublisher;

	public SendChannelMessageCommand(MessageService messageService, RealtimeEventPublisher realtimeEventPublisher) {
		this.messageService = messageService;
		this.realtimeEventPublisher = realtimeEventPublisher;
	}

	@Override
	protected void preExecute(SendChannelMessageInput input) {
		log.info("User {} sending message to channel {}", input.userId(), input.channelId());
	}

	@Override
	protected MessageResponseDto onExecute(SendChannelMessageInput input) {
		MessageResponseDto response = messageService.createChannelMessage(input.workspaceId(),input.channelId(), input.userId(), input.request());
		RealtimeEvent<Object> event = RealtimeEvent.now(
			RealtimeEventTypeEnum.MESSAGE_CREATED,
			input.workspaceId().toString(),
			input.channelId().toString(),
			response
		);

		realtimeEventPublisher.publishToChannel(ApiRoutes.TOPIC_CHANNELS + input.channelId(), event);

		return response;
	}

	@Override
    protected void postExecute(MessageResponseDto output) {
        log.info("Message {} created and broadcast", output.id());
    }
}
