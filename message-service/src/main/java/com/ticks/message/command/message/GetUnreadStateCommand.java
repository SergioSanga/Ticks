package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetUnreadStateInput;
import com.ticks.message.dto.response.UnreadStateResponseDto;
import com.ticks.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class GetUnreadStateCommand extends CommandExecutor<GetUnreadStateInput, UnreadStateResponseDto> {

    private final MessageService messageService;

    public GetUnreadStateCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected UnreadStateResponseDto onExecute(GetUnreadStateInput input) {
        return messageService.getUnreadState(input.workspaceId(), input.userId(), input.conversationId());
    }
}
