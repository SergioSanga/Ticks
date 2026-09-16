package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.SetMessagePinnedInput;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessagePinService;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SetMessagePinnedCommand extends CommandExecutor<SetMessagePinnedInput, MessageResponseDto> {
    private final MessagePinService messagePinService;
    private final RealtimeEventPublisher realtimeEventPublisher;
    private final MessageEventPublisher messageEventPublisher;

    @Override
    protected MessageResponseDto onExecute(SetMessagePinnedInput input) {
        var result = messagePinService.setPinned(input.messageId(), input.userId(), input.pinned());
        var message = result.message();
        if (result.changed()) {
            var type = input.pinned() ? RealtimeEventTypeEnum.MESSAGE_PINNED : RealtimeEventTypeEnum.MESSAGE_UNPINNED;
            RealtimeEvent<Object> event = RealtimeEvent.now(type, message.workspaceId().toString(),
                message.conversationId().toString(), message);
            realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + message.conversationId(), event);
            if (input.pinned()) {
                messageEventPublisher.publishMessagePinned(message, input.userId(), result.recipientIds());
            }
        }
        return message;
    }
}
