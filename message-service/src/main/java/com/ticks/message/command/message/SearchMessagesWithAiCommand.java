package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SearchMessagesWithAiInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SearchMessagesWithAiCommand extends CommandExecutor<SearchMessagesWithAiInput, Page<MessageResponseDto>> {

    private final MessageService messageService;

    public SearchMessagesWithAiCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected void preExecute(SearchMessagesWithAiInput input) {
        if (input.from() != null && input.to() != null && input.to().isBefore(input.from())) {
            throw new BadRequestException("error.message.search.invalid_date_range");
        }
    }

    @Override
    protected Page<MessageResponseDto> onExecute(SearchMessagesWithAiInput input) {
        return messageService.searchWithAi(
            input.workspaceId(),
            input.userId(),
            input.query(),
            input.channelId(),
            input.from(),
            input.to(),
            input.authorId(),
            input.topK()
        );
    }
}
