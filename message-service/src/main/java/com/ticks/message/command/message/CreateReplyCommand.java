package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.CreateReplyInput;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessageService;
import com.ticks.message.service.ThreadFollowerService;
import com.ticks.message.service.ThreadNotificationContext;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class CreateReplyCommand extends CommandExecutor<CreateReplyInput, MessageResponseDto> {

    private final MessageService messageService;
    private final RealtimeEventPublisher realtimeEventPublisher;
    private final MessageEventPublisher messageEventPublisher;
    private final ThreadFollowerService threadFollowerService;

    @Autowired
    public CreateReplyCommand(MessageService messageService, RealtimeEventPublisher realtimeEventPublisher,
                               MessageEventPublisher messageEventPublisher,
                               ThreadFollowerService threadFollowerService) {
        this.messageService = messageService;
        this.realtimeEventPublisher = realtimeEventPublisher;
        this.messageEventPublisher = messageEventPublisher;
        this.threadFollowerService = threadFollowerService;
    }

    public CreateReplyCommand(MessageService messageService, RealtimeEventPublisher realtimeEventPublisher,
                              MessageEventPublisher messageEventPublisher) {
        this(messageService, realtimeEventPublisher, messageEventPublisher, null);
    }

    @Override
    protected void preExecute(CreateReplyInput input) {
        log.info("User {} replying to message {} in channel {}", input.userId(), input.messageId(), input.conversationId());
    }

    @Override
    protected MessageResponseDto onExecute(CreateReplyInput input) {
        ThreadNotificationContext context = messageService.getThreadNotificationContext(
            input.conversationId(), input.messageId(), input.userId());
        CreateMessageRequestDto requestWithParent = new CreateMessageRequestDto(
            input.request().content(),
            input.request().messageType(),
            input.messageId(),
            input.request().fileItemIds()
        );
        MessageResponseDto response = messageService.sendMessage(input.conversationId(), input.userId(), requestWithParent);
        if (threadFollowerService != null) {
            threadFollowerService.autoFollow(input.messageId(), input.userId(), input.conversationId());
        }
        RealtimeEvent<Object> event = RealtimeEvent.now(
            RealtimeEventTypeEnum.MESSAGE_CREATED,
            response.workspaceId().toString(),
            input.conversationId().toString(),
            response
        );
        realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + input.conversationId(), event);
        messageEventPublisher.publishMentions(response, input.request().content());
        List<UUID> followerIds = threadFollowerService == null
            ? List.of()
            : threadFollowerService.activeFollowerIds(input.messageId(), input.userId());
        messageEventPublisher.publishThreadReply(response, context, followerIds);
        return response;
    }

    @Override
    protected void postExecute(MessageResponseDto output) {
        log.info("Reply {} created in thread {}", output.id(), output.parentId());
    }
}
