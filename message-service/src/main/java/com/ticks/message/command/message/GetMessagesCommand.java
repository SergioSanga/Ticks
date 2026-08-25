package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetMessagesInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class GetMessagesCommand extends CommandExecutor<GetMessagesInput, List<MessageResponseDto>> {

    private final MessageService messageService;

    public GetMessagesCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected List<MessageResponseDto> onExecute(GetMessagesInput input) {
        return messageService.getMessages(input.conversationId(), input.userId(), input.before(), input.limit());
    }
}
