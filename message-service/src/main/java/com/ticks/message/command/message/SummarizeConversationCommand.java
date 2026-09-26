package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SummarizeUnreadInput;
import com.ticks.message.dto.response.UnreadSummaryResponseDto;
import com.ticks.message.service.MessageService;
import org.springframework.stereotype.Service;

@Service
public class SummarizeConversationCommand extends CommandExecutor<SummarizeUnreadInput, UnreadSummaryResponseDto> {

    private final MessageService messageService;

    public SummarizeConversationCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected UnreadSummaryResponseDto onExecute(SummarizeUnreadInput input) {
        return messageService.summarizeConversation(
            input.workspaceId(), input.userId(), input.conversationId(), input.mode());
    }
}
