package com.ticks.message.command.direct;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SetConversationPinnedInput;
import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.service.DirectConversationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SetDirectConversationPinnedCommand extends CommandExecutor<SetConversationPinnedInput, ConversationResponseDto> {

    private final DirectConversationService directConversationService;

    public SetDirectConversationPinnedCommand(DirectConversationService directConversationService) {
        this.directConversationService = directConversationService;
    }

    @Override
    protected void preExecute(SetConversationPinnedInput input) {
        log.info("Setting pinned={} for conversation {} / user {}", input.pinned(), input.conversationId(), input.userId());
    }

    @Override
    protected ConversationResponseDto onExecute(SetConversationPinnedInput input) {
        return directConversationService.setPinned(input.workspaceId(), input.conversationId(), input.userId(), input.pinned());
    }

    @Override
    protected void postExecute(ConversationResponseDto output) {
        log.info("Pinned set for conversation {}", output.id());
    }
}
