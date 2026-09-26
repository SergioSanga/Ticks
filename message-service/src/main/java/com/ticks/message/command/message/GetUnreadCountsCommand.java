package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetUnreadCountsInput;
import com.ticks.message.dto.response.ConversationUnreadCountDto;
import com.ticks.message.service.MessageService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GetUnreadCountsCommand extends CommandExecutor<GetUnreadCountsInput, List<ConversationUnreadCountDto>> {

    private final MessageService messageService;

    public GetUnreadCountsCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected List<ConversationUnreadCountDto> onExecute(GetUnreadCountsInput input) {
        return messageService.getUnreadCounts(input.workspaceId(), input.userId());
    }
}
