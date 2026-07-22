package com.ticks.message.command.direct;

import java.util.List;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.service.DirectConversationService;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class GetDirectConversationsCommand extends CommandExecutor<GetDirectConversationsInput, List<ConversationResponseDto>>{

	private final DirectConversationService directConversationService;

	public GetDirectConversationsCommand(DirectConversationService directConversationService) {
		this.directConversationService = directConversationService;
	}

	@Override
	protected List<ConversationResponseDto> onExecute(GetDirectConversationsInput input) {
		return directConversationService.getConversations(input.workspaceId(), input.userId());
	}
}
