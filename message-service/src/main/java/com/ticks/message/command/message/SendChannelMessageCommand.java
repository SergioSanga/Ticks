package com.ticks.message.command.message;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SendChannelMessageInput;
import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessageService;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class SendChannelMessageCommand extends CommandExecutor<SendChannelMessageInput, MessageResponseDto> {
	
	private final MessageService messageService;
	private final RealtimeEventPublisher realtimeEventPublisher;
	private final MessageEventPublisher messageEventPublisher;

	public SendChannelMessageCommand(MessageService messageService, RealtimeEventPublisher realtimeEventPublisher,
									 MessageEventPublisher messageEventPublisher) {
		this.messageService = messageService;
		this.realtimeEventPublisher = realtimeEventPublisher;
		this.messageEventPublisher = messageEventPublisher;
	}

	@Override
	protected void preExecute(SendChannelMessageInput input) {
		log.info("User {} sending message to channel {}", input.userId(), input.channelId());
	}

	@Override
	protected MessageResponseDto onExecute(SendChannelMessageInput input) {
		MessageResponseDto response = messageService.createChannelMessage(input.channelId(), input.userId(), input.request());
		RealtimeEvent<Object> event = RealtimeEvent.now(
			RealtimeEventTypeEnum.MESSAGE_CREATED,
			response.workspaceId().toString(),
			input.channelId().toString(),
			response
		);

		realtimeEventPublisher.publishToChannel(ApiRoutes.TOPIC_CHANNELS + input.channelId(), event);
		messageEventPublisher.publishMentions(response, input.request().content());

		return response;
	}

	@Override
    protected void postExecute(MessageResponseDto output) {
        log.info("Message {} created and broadcast", output.id());
    }
}
