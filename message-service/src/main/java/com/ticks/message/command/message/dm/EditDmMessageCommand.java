package com.ticks.message.command.message.dm;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.EditDmMessageInput;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.service.DirectMessageService;
import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class EditDmMessageCommand extends CommandExecutor<EditDmMessageInput, DmMessageResponseDto> {

	private final DirectMessageService directMessageService;
	private final RealtimeEventPublisher realtimeEventPublisher;

	public EditDmMessageCommand(DirectMessageService directMessageService, RealtimeEventPublisher realtimeEventPublisher) {
		this.directMessageService = directMessageService;
		this.realtimeEventPublisher = realtimeEventPublisher;
	}

	@Override
	protected void preExecute(EditDmMessageInput input) {
		log.info("User {} editing DM message {} in conversation {}", input.userId(), input.messageId(), input.dmId());
	}

	@Override
	protected DmMessageResponseDto onExecute(EditDmMessageInput input) {
		DmMessageResponseDto response = directMessageService.editMessage(
			input.dmId(), input.messageId(), input.userId(), input.request());

		RealtimeEvent<Object> event = RealtimeEvent.now(
			RealtimeEventTypeEnum.DM_MESSAGE_UPDATED,
			response.workspaceId().toString(),
			input.dmId().toString(),
			response
		);

		realtimeEventPublisher.publishToUser(response.senderId().toString(), ApiRoutes.QUEUE_DM, event);
		realtimeEventPublisher.publishToUser(response.recipientId().toString(), ApiRoutes.QUEUE_DM, event);

		return response;
	}

	@Override
	protected void postExecute(DmMessageResponseDto output) {
		log.info("DM message {} edited and broadcast", output.id());
	}
}
