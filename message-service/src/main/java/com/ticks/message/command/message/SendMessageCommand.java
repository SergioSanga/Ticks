package com.ticks.message.command.message;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SendMessageInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.repository.ConversationMemberRepository;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessageService;
import com.ticks.message.service.ThreadFollowerService;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

@Service
@Slf4j
public class SendMessageCommand extends CommandExecutor<SendMessageInput, MessageResponseDto> {

	private final MessageService messageService;
	private final RealtimeEventPublisher realtimeEventPublisher;
	private final MessageEventPublisher messageEventPublisher;
	private final ConversationMemberRepository conversationMemberRepository;
	private final ThreadFollowerService threadFollowerService;

	@Autowired
	public SendMessageCommand(MessageService messageService, RealtimeEventPublisher realtimeEventPublisher,
									 MessageEventPublisher messageEventPublisher,
									 ConversationMemberRepository conversationMemberRepository,
									 ThreadFollowerService threadFollowerService) {
		this.messageService = messageService;
		this.realtimeEventPublisher = realtimeEventPublisher;
		this.messageEventPublisher = messageEventPublisher;
		this.conversationMemberRepository = conversationMemberRepository;
		this.threadFollowerService = threadFollowerService;
	}

	public SendMessageCommand(MessageService messageService, RealtimeEventPublisher realtimeEventPublisher,
									 MessageEventPublisher messageEventPublisher,
									 ConversationMemberRepository conversationMemberRepository) {
		this(messageService, realtimeEventPublisher, messageEventPublisher, conversationMemberRepository, null);
	}

	@Override
	protected void preExecute(SendMessageInput input) {
		log.info("User {} sending message to conversation {}", input.userId(), input.conversationId());
	}

	@Override
	protected MessageResponseDto onExecute(SendMessageInput input) {
		MessageResponseDto response = messageService.sendMessage(input.conversationId(), input.userId(), input.request());
		if (response.parentId() == null && threadFollowerService != null) {
			threadFollowerService.autoFollow(response.id(), input.userId(), input.conversationId());
		}
		RealtimeEvent<Object> event = RealtimeEvent.now(
			RealtimeEventTypeEnum.MESSAGE_CREATED,
			response.workspaceId().toString(),
			input.conversationId().toString(),
			response
		);

		realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + input.conversationId(), event);

		if (response.conversationType() == ConversationTypeEnum.DIRECT) {
			UUID recipientId = resolveOtherParticipant(input.conversationId(), input.userId());
			messageEventPublisher.publishDirectMessageCreated(response, recipientId);
		} else {
			messageEventPublisher.publishMentions(response, input.request().content());
		}

		return response;
	}

	@Override
    protected void postExecute(MessageResponseDto output) {
        log.info("Message {} created and broadcast", output.id());
    }

	private UUID resolveOtherParticipant(UUID conversationId, UUID senderId) {
		return conversationMemberRepository.findByConversation_Id(conversationId).stream()
			.map(ConversationMemberEntity::getUserId)
			.filter(userId -> !userId.equals(senderId))
			.findFirst()
			.orElseThrow(() -> new IllegalStateException("Direct conversation " + conversationId + " has no other participant"));
	}
}
