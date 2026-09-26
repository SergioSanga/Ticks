package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SummarizeUnreadInput;
import com.ticks.message.dto.response.UnreadSummaryResponseDto;
import com.ticks.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SummarizeUnreadCommand extends CommandExecutor<SummarizeUnreadInput, UnreadSummaryResponseDto> {

    private final MessageService messageService;

    public SummarizeUnreadCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected UnreadSummaryResponseDto onExecute(SummarizeUnreadInput input) {
        return messageService.summarizeUnread(input.workspaceId(), input.userId(), input.conversationId(), input.mode());
    }
}
