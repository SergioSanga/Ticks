package com.ticks.message.command.message;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.DeleteMessageInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageService;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class DeleteMessageCommand extends CommandExecutor<DeleteMessageInput, MessageResponseDto> {

	private final MessageService messageService;
	private final RealtimeEventPublisher realtimeEventPublisher;

	public DeleteMessageCommand(MessageService messageService, RealtimeEventPublisher realtimeEventPublisher) {
		this.messageService = messageService;
		this.realtimeEventPublisher = realtimeEventPublisher;
	}

	@Override
	protected void preExecute(DeleteMessageInput input) {
		log.info("User {} deleting message {} in channel {}", input.userId(), input.messageId(), input.conversationId());
	}

	@Override
	protected MessageResponseDto onExecute(DeleteMessageInput input) {
		MessageResponseDto response = messageService.deleteMessage(
			input.conversationId(), input.messageId(), input.userId());

		RealtimeEvent<Object> event = RealtimeEvent.now(
			RealtimeEventTypeEnum.MESSAGE_DELETED,
			response.workspaceId().toString(),
			input.conversationId().toString(),
			response
		);
		realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + input.conversationId(), event);

		return response;
	}

	@Override
	protected void postExecute(MessageResponseDto output) {
		log.info("Message {} deleted and broadcast", output.id());
	}
}
