package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetChannelMessagesInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class GetChannelMessagesCommand extends CommandExecutor<GetChannelMessagesInput, List<MessageResponseDto>> {

    private final MessageService messageService;

    public GetChannelMessagesCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected List<MessageResponseDto> onExecute(GetChannelMessagesInput input) {
        return messageService.getChannelMessages(input.channelId(), input.userId(), input.before(), input.limit());
    }
}
