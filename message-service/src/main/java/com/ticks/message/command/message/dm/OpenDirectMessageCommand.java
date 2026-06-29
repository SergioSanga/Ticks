package com.ticks.message.command.message.dm;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.OpenDirectMessageInput;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.service.DirectMessageService;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class OpenDirectMessageCommand extends CommandExecutor<OpenDirectMessageInput, DirectMessageResponseDto> {
	
	private final DirectMessageService directMessageService;

	public OpenDirectMessageCommand(DirectMessageService directMessageService) {
		this.directMessageService = directMessageService;
	}

	@Override
	protected void preExecute(OpenDirectMessageInput input) {
		log.info("User {} opening DM with {} in workspace {}", input.requesterId(), input.targetUserId(), input.workspaceId());
	}

	@Override
	protected DirectMessageResponseDto onExecute(OpenDirectMessageInput input) {
		return directMessageService.openConversation(input.workspaceId(), input.requesterId(), input.targetUserId());
	}
}
