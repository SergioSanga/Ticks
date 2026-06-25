package com.ticks.message.command.message.dm;

import java.util.List;

import org.springframework.stereotype.Service;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetDmMessagesInput;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.service.DirectMessageService;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class GetDmMessagesCommand extends CommandExecutor<GetDmMessagesInput, List<DmMessageResponseDto>>{

	private final DirectMessageService directMessageService;

	public GetDmMessagesCommand(DirectMessageService directMessageService) {
		this.directMessageService = directMessageService;
	}

	@Override
	protected List<DmMessageResponseDto> onExecute(GetDmMessagesInput input) {
		return directMessageService.getMessages(input.workspaceId(), input.dmId(), input.requestId());
	}
}
