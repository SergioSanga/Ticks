package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.ListReactionsInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.dto.response.ReactionAggregateDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.MessageReactionEntity;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageReactionRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.ConversationAccessGuard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ListReactionsCommand extends CommandExecutor<ListReactionsInput, List<ReactionAggregateDto>> {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final MessageReactionRepository reactionRepository;
    private final ConversationAccessGuard conversationAccessGuard;
    private final WorkspaceServiceClient workspaceServiceClient;

    public ListReactionsCommand(ConversationRepository conversationRepository,
                                MessageRepository messageRepository,
                                MessageReactionRepository reactionRepository,
                                ConversationAccessGuard conversationAccessGuard,
                                WorkspaceServiceClient workspaceServiceClient) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.reactionRepository = reactionRepository;
        this.conversationAccessGuard = conversationAccessGuard;
        this.workspaceServiceClient = workspaceServiceClient;
    }

    @Override
    protected void preExecute(ListReactionsInput input) {
        log.info("User {} listing reactions for message {} in conversation {}", input.userId(), input.messageId(), input.conversationId());
    }

    @Override
    @Transactional(readOnly = true)
    protected List<ReactionAggregateDto> onExecute(ListReactionsInput input) {
        validateConversationMembership(input.conversationId(), input.userId());

        messageRepository.findByIdAndConversation_Id(input.messageId(), input.conversationId())
            .orElseThrow(() -> new NotFoundException("error.message.notFound"));

        List<MessageReactionEntity> all = reactionRepository.findByMessageId(input.messageId());

        if (all.isEmpty()) {
            return List.of();
        }

        Map<String, Long> counts = all.stream()
            .collect(Collectors.groupingBy(MessageReactionEntity::getEmoji, Collectors.counting()));

        Set<String> reactedEmojis = all.stream()
            .filter(r -> r.getUserId().equals(input.userId()))
            .map(MessageReactionEntity::getEmoji)
            .collect(Collectors.toSet());

        return counts.entrySet().stream()
            .map(entry -> new ReactionAggregateDto(entry.getKey(), entry.getValue(), reactedEmojis.contains(entry.getKey())))
            .toList();
    }

    private void validateConversationMembership(java.util.UUID conversationId, java.util.UUID userId) {
        ConversationEntity conversation = conversationRepository.findById(conversationId)
            .orElseThrow(() -> new NotFoundException("error.conversation.notFound"));

        if (conversation.getType() == ConversationTypeEnum.CHANNEL) {
            workspaceServiceClient.getWorkspaceMemberRole(conversation.getWorkspaceId(), userId);
        }
        conversationAccessGuard.ensureVisible(conversation, userId);
    }
}
