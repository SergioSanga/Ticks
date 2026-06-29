package com.ticks.message.command.message.dm;

import java.util.List;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.service.DirectMessageService;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class GetDirectConversationsCommand extends CommandExecutor<GetDirectConversationsInput, List<DirectMessageResponseDto>>{
	
	private final DirectMessageService directMessageService;

	public GetDirectConversationsCommand(DirectMessageService directMessageService) {
		this.directMessageService = directMessageService;
	}

	@Override
	protected List<DirectMessageResponseDto> onExecute(GetDirectConversationsInput input) {
		return directMessageService.getConversations(input.workspaceId(), input.userId());
	}
}
