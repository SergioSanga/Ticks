package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.AddReactionInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.dto.response.ReactionAggregateDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.entity.MessageReactionEntity;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageReactionRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.ConversationAccessGuard;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AddReactionCommand extends CommandExecutor<AddReactionInput, ReactionAggregateDto> {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final MessageReactionRepository reactionRepository;
    private final ConversationAccessGuard conversationAccessGuard;
    private final WorkspaceServiceClient workspaceServiceClient;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public AddReactionCommand(ConversationRepository conversationRepository,
                              MessageRepository messageRepository,
                              MessageReactionRepository reactionRepository,
                              ConversationAccessGuard conversationAccessGuard,
                              WorkspaceServiceClient workspaceServiceClient,
                              RealtimeEventPublisher realtimeEventPublisher) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.reactionRepository = reactionRepository;
        this.conversationAccessGuard = conversationAccessGuard;
        this.workspaceServiceClient = workspaceServiceClient;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    @Override
    protected void preExecute(AddReactionInput input) {
        log.info("User {} adding reaction {} to message {} in conversation {}", input.userId(), input.emoji(), input.messageId(), input.conversationId());
    }

    @Override
    @Transactional
    protected ReactionAggregateDto onExecute(AddReactionInput input) {
        ConversationEntity conversation = validateConversationMembership(input.conversationId(), input.userId());

        MessageEntity message = messageRepository.findByIdAndConversation_Id(input.messageId(), input.conversationId())
            .orElseThrow(() -> new NotFoundException("error.message.notFound"));

        String emoji = input.emoji().trim();

        // check if already reacted
        if (reactionRepository.existsByMessageIdAndUserIdAndEmoji(input.messageId(), input.userId(), emoji)) {
            log.info("User {} already reacted with {} to message {}", input.userId(), emoji, input.messageId());
            long count = countForEmoji(input.messageId(), emoji);
            return new ReactionAggregateDto(emoji, count, true);
        }

        MessageReactionEntity entity = new MessageReactionEntity();
        entity.setMessage(message);
        entity.setUserId(input.userId());
        entity.setEmoji(emoji);
        reactionRepository.save(entity);

        long count = countForEmoji(input.messageId(), emoji);
        ReactionAggregateDto aggregate = new ReactionAggregateDto(emoji, count, true);

        // publish realtime event
        Map<String, Object> payload = Map.of(
            "messageId", input.messageId().toString(),
            "emoji", emoji,
            "userId", input.userId().toString(),
            "count", count
        );

        RealtimeEvent<Object> event = RealtimeEvent.now(
            RealtimeEventTypeEnum.REACTION_ADDED,
            conversation.getWorkspaceId().toString(),
            input.conversationId().toString(),
            payload
        );
        realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + input.conversationId(), event);

        return aggregate;
    }

    @Override
    protected void postExecute(ReactionAggregateDto output) {
        log.info("Reaction {} added with count {}", output.emoji(), output.count());
    }

    private ConversationEntity validateConversationMembership(java.util.UUID conversationId, java.util.UUID userId) {
        ConversationEntity conversation = conversationRepository.findById(conversationId)
            .orElseThrow(() -> new NotFoundException("error.conversation.notFound"));

        if (conversation.getType() == ConversationTypeEnum.CHANNEL) {
            workspaceServiceClient.getWorkspaceMemberRole(conversation.getWorkspaceId(), userId);
        }
        conversationAccessGuard.ensureVisible(conversation, userId);
        return conversation;
    }

    private long countForEmoji(java.util.UUID messageId, String emoji) {
        List<Object[]> counts = reactionRepository.countByMessageIdGroupByEmoji(messageId);
        return counts.stream()
            .filter(row -> emoji.equals(row[0]))
            .map(row -> (Long) row[1])
            .findFirst()
            .orElse(1L);
    }
}
