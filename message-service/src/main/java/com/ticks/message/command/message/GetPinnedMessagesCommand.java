package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetPinnedMessagesInput;
import com.ticks.message.dto.response.PinnedMessagesResponseDto;
import com.ticks.message.service.MessagePinService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetPinnedMessagesCommand extends CommandExecutor<GetPinnedMessagesInput, PinnedMessagesResponseDto> {
    private final MessagePinService messagePinService;

    @Override
    protected PinnedMessagesResponseDto onExecute(GetPinnedMessagesInput input) {
        return messagePinService.list(input.channelId(), input.userId(), input.pageable());
    }
}
