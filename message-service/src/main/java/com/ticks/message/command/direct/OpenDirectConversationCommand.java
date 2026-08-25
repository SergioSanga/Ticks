package com.ticks.message.command.direct;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.OpenDirectConversationInput;
import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.service.DirectConversationService;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class OpenDirectConversationCommand extends CommandExecutor<OpenDirectConversationInput, ConversationResponseDto> {

	private final DirectConversationService directConversationService;

	public OpenDirectConversationCommand(DirectConversationService directConversationService) {
		this.directConversationService = directConversationService;
	}

	@Override
	protected void preExecute(OpenDirectConversationInput input) {
		log.info("User {} opening DM with {} in workspace {}", input.requesterId(), input.targetUserId(), input.workspaceId());
	}

	@Override
	protected ConversationResponseDto onExecute(OpenDirectConversationInput input) {
		return directConversationService.openConversation(input.workspaceId(), input.requesterId(), input.targetUserId());
	}
}
