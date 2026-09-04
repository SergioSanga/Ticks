package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.RemoveReactionInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.exception.ForbiddenException;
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

@Service
@Slf4j
public class RemoveReactionCommand extends CommandExecutor<RemoveReactionInput, Void> {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final MessageReactionRepository reactionRepository;
    private final ConversationAccessGuard conversationAccessGuard;
    private final WorkspaceServiceClient workspaceServiceClient;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public RemoveReactionCommand(ConversationRepository conversationRepository,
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
    protected void preExecute(RemoveReactionInput input) {
        log.info("User {} removing reaction {} from message {} in conversation {}", input.userId(), input.emoji(), input.messageId(), input.conversationId());
    }

    @Override
    @Transactional
    protected Void onExecute(RemoveReactionInput input) {
        ConversationEntity conversation = validateConversationMembership(input.conversationId(), input.userId());

        messageRepository.findByIdAndConversation_Id(input.messageId(), input.conversationId())
            .orElseThrow(() -> new NotFoundException("error.message.notFound"));

        String emoji = input.emoji().trim();

        // check own reaction
        boolean exists = reactionRepository.existsByMessageIdAndUserIdAndEmoji(input.messageId(), input.userId(), emoji);
        if (!exists) {
            // if no reaction at all with that emoji/user, check if someone else's? but we treat as not found / forbidden
            // distinguish: if any reaction exists but not own, forbid
            // search for any with that emoji
            List<Object[]> all = reactionRepository.countByMessageIdGroupByEmoji(input.messageId());
            // if emoji exists at all but not by this user, it's forbidden to delete other's reaction
            boolean emojiExists = all.stream().anyMatch(row -> emoji.equals(row[0]));
            if (emojiExists) {
                throw new ForbiddenException("error.reaction.forbidden");
            }
            throw new NotFoundException("error.reaction.notFound");
        }

        reactionRepository.deleteByMessageIdAndUserIdAndEmoji(input.messageId(), input.userId(), emoji);

        long remaining = reactionRepository.countByMessageIdGroupByEmoji(input.messageId()).stream()
            .filter(row -> emoji.equals(row[0]))
            .map(row -> (Long) row[1])
            .findFirst()
            .orElse(0L);

        Map<String, Object> payload = Map.of(
            "messageId", input.messageId().toString(),
            "emoji", emoji,
            "userId", input.userId().toString(),
            "count", remaining
        );

        RealtimeEvent<Object> event = RealtimeEvent.now(
            RealtimeEventTypeEnum.REACTION_REMOVED,
            conversation.getWorkspaceId().toString(),
            input.conversationId().toString(),
            payload
        );
        realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + input.conversationId(), event);

        return null;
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
}
