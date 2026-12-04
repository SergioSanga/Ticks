package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetConversationFilesInput;
import com.ticks.message.dto.response.ConversationFileResponseDto;
import com.ticks.message.service.ConversationFileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class GetConversationFilesCommand
        extends CommandExecutor<GetConversationFilesInput, List<ConversationFileResponseDto>> {

    private final ConversationFileService conversationFileService;

    public GetConversationFilesCommand(ConversationFileService conversationFileService) {
        this.conversationFileService = conversationFileService;
    }

    @Override
    protected List<ConversationFileResponseDto> onExecute(GetConversationFilesInput input) {
        return conversationFileService.listByConversation(
                input.conversationId(), input.userId(), input.limit());
    }
}
