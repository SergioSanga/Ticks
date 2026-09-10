package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SearchMessagesInWorkspaceInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SearchMessagesInWorkspaceCommand extends CommandExecutor<SearchMessagesInWorkspaceInput, Page<MessageResponseDto>> {

    private final MessageService messageService;

    public SearchMessagesInWorkspaceCommand(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    protected void preExecute(SearchMessagesInWorkspaceInput input) {
        if (input.from() != null && input.to() != null && input.to().isBefore(input.from())) {
            throw new BadRequestException("error.message.search.invalid_date_range");
        }
    }

    @Override
    protected Page<MessageResponseDto> onExecute(SearchMessagesInWorkspaceInput input) {
        return messageService.searchMessagesInWorkspace(
            input.workspaceId(),
            input.userId(),
            input.query(),
            input.channelId(),
            input.from(),
            input.to(),
            input.authorId(),
            input.pageable()
        );
    }
}