package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.MarkConversationReadInput;
import com.ticks.message.service.MessageService;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@Slf4j
public class MarkConversationReadCommand extends CommandExecutor<MarkConversationReadInput, Void> {

    private final MessageService messageService;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public MarkConversationReadCommand(MessageService messageService,
                                       RealtimeEventPublisher realtimeEventPublisher) {
        this.messageService = messageService;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    @Override
    protected Void onExecute(MarkConversationReadInput input) {
        messageService.markConversationRead(input.workspaceId(), input.userId(), input.conversationId());
        Map<String, Object> payload = Map.of(
            "userId", input.userId().toString(),
            "readAt", LocalDateTime.now().toString()
        );
        RealtimeEvent<Object> event = RealtimeEvent.now(
            RealtimeEventTypeEnum.CONVERSATION_READ,
            input.workspaceId().toString(),
            input.conversationId().toString(),
            payload
        );
        realtimeEventPublisher.publishToConversation(
            WebSocketRoutes.TOPIC_CONVERSATIONS + input.conversationId(), event);
        return null;
    }
}
