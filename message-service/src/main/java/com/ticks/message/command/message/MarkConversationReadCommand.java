package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.MarkConversationReadInput;
import com.ticks.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class MarkConversationReadCommand extends CommandExecutor<MarkConversationReadInput, Void> {

    private final MessageService messageService;

    public MarkConversationReadCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected Void onExecute(MarkConversationReadInput input) {
        messageService.markConversationRead(input.workspaceId(), input.userId(), input.conversationId());
        return null;
    }
}
