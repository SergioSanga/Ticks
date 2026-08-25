package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetThreadRepliesInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GetThreadRepliesCommand extends CommandExecutor<GetThreadRepliesInput, List<MessageResponseDto>> {

    private final MessageService messageService;

    public GetThreadRepliesCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected List<MessageResponseDto> onExecute(GetThreadRepliesInput input) {
        return messageService.getThreadReplies(input.conversationId(), input.messageId(), input.userId());
    }
}
