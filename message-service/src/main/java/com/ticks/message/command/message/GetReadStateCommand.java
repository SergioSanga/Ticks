package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetUnreadStateInput;
import com.ticks.message.dto.response.ConversationReadStateResponseDto;
import com.ticks.message.service.MessageService;
import org.springframework.stereotype.Service;

@Service
public class GetReadStateCommand extends CommandExecutor<GetUnreadStateInput, ConversationReadStateResponseDto> {

    private final MessageService messageService;

    public GetReadStateCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected ConversationReadStateResponseDto onExecute(GetUnreadStateInput input) {
        return messageService.getReadState(input.workspaceId(), input.userId(), input.conversationId());
    }
}
