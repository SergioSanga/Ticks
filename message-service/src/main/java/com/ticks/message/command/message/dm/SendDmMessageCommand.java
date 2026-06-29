package com.ticks.message.command.message.dm;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SendDmMessageInput;
import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.service.DirectMessageService;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;

import lombok.extern.slf4j.Slf4j;


@Service
@Slf4j
public class SendDmMessageCommand extends CommandExecutor<SendDmMessageInput, DmMessageResponseDto> {
	private final DirectMessageService directMessageService;
	private final RealtimeEventPublisher realtimeEventPublisher;
	private final MessageEventPublisher messageEventPublisher;

	public SendDmMessageCommand(DirectMessageService directMessageService, RealtimeEventPublisher realtimeEventPublisher,
								MessageEventPublisher messageEventPublisher) {
		this.directMessageService = directMessageService;
		this.realtimeEventPublisher = realtimeEventPublisher;
		this.messageEventPublisher = messageEventPublisher;
	}

	@Override
	protected DmMessageResponseDto onExecute(SendDmMessageInput input) {
		DmMessageResponseDto response= directMessageService.sendMessage(
			input.dmId(), input.senderId(), input.request()
		);

		RealtimeEvent<Object> event = RealtimeEvent.now(RealtimeEventTypeEnum.DM_MESSAGE_CREATED, response.workspaceId().toString(), input.dmId().toString(), response);

		realtimeEventPublisher.publishToUser(input.senderId().toString(), ApiRoutes.QUEUE_DM, event);
		realtimeEventPublisher.publishToUser(response.recipientId().toString(), ApiRoutes.QUEUE_DM, event);
		messageEventPublisher.publishDirectMessageCreated(response);

		return response;
	}

	@Override
	protected void postExecute(DmMessageResponseDto output) {
        log.info("DM message {} sent and broadcast", output.id());
    }
}
