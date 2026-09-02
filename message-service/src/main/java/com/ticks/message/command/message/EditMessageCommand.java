package com.ticks.message.command.message;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.EditMessageInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessageService;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class EditMessageCommand extends CommandExecutor<EditMessageInput, MessageResponseDto> {

	private final MessageService messageService;
	private final RealtimeEventPublisher realtimeEventPublisher;
	private final MessageEventPublisher messageEventPublisher;

	public EditMessageCommand(MessageService messageService,
							  RealtimeEventPublisher realtimeEventPublisher,
							  MessageEventPublisher messageEventPublisher) {
		this.messageService = messageService;
		this.realtimeEventPublisher = realtimeEventPublisher;
		this.messageEventPublisher = messageEventPublisher;
	}

	@Override
	protected void preExecute(EditMessageInput input) {
		log.info("User {} editing message {} in channel {}", input.userId(), input.messageId(), input.conversationId());
	}

	@Override
	protected MessageResponseDto onExecute(EditMessageInput input) {
		MessageResponseDto response = messageService.editMessage(
			input.conversationId(), input.messageId(), input.userId(), input.request());

		RealtimeEvent<Object> event = RealtimeEvent.now(
			RealtimeEventTypeEnum.MESSAGE_UPDATED,
			response.workspaceId().toString(),
			input.conversationId().toString(),
			response
		);
		realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + input.conversationId(), event);

		messageEventPublisher.publishMentions(response, input.request().content());

		return response;
	}

	@Override
	protected void postExecute(MessageResponseDto output) {
		log.info("Message {} edited and broadcast", output.id());
	}
}
