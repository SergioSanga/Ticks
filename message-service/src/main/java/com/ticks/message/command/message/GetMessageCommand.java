package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetMessageInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageService;
import org.springframework.stereotype.Service;

@Service
public class GetMessageCommand extends CommandExecutor<GetMessageInput, MessageResponseDto> {

    private final MessageService messageService;

    public GetMessageCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected MessageResponseDto onExecute(GetMessageInput input) {
        return messageService.getMessage(input.conversationId(), input.messageId(), input.userId());
    }
}
