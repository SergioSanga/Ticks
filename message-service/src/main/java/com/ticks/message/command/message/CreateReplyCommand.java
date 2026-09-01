package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.CreateReplyInput;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.entity.ThreadFollowerEntity;
import com.ticks.message.repository.ThreadFollowerRepository;
import com.ticks.message.service.MessageEventPublisher;
import com.ticks.message.service.MessageService;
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
    private final ThreadFollowerRepository threadFollowerRepository;

    @Autowired
    public CreateReplyCommand(MessageService messageService, RealtimeEventPublisher realtimeEventPublisher,
                              MessageEventPublisher messageEventPublisher,
                              ThreadFollowerRepository threadFollowerRepository) {
        this.messageService = messageService;
        this.realtimeEventPublisher = realtimeEventPublisher;
        this.messageEventPublisher = messageEventPublisher;
        this.threadFollowerRepository = threadFollowerRepository;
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
        CreateMessageRequestDto requestWithParent = new CreateMessageRequestDto(
            input.request().content(),
            input.request().messageType(),
            input.messageId(),
            input.request().fileItemIds()
        );
        MessageResponseDto response = messageService.sendMessage(input.conversationId(), input.userId(), requestWithParent);
        if (threadFollowerRepository != null
            && !threadFollowerRepository.existsByThreadIdAndUserId(input.messageId(), input.userId())) {
            threadFollowerRepository.save(new ThreadFollowerEntity(input.messageId(), input.userId(), input.conversationId()));
            log.info("Auto-followed thread {} for user {}", input.messageId(), input.userId());
        }
        RealtimeEvent<Object> event = RealtimeEvent.now(
            RealtimeEventTypeEnum.MESSAGE_CREATED,
            response.workspaceId().toString(),
            input.conversationId().toString(),
            response
        );
        realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + input.conversationId(), event);
        messageEventPublisher.publishMentions(response, input.request().content());
        List<UUID> threadParticipantIds = messageService.getThreadParticipantIds(input.messageId());
        messageEventPublisher.publishThreadReply(response, threadParticipantIds);
        return response;
    }

    @Override
    protected void postExecute(MessageResponseDto output) {
        log.info("Reply {} created in thread {}", output.id(), output.parentId());
    }
}
