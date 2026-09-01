package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetFollowStatusInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.repository.ThreadFollowerRepository;
import com.ticks.message.service.ConversationAccessGuard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class GetFollowStatusCommand extends CommandExecutor<GetFollowStatusInput, Boolean> {

    private final ThreadFollowerRepository threadFollowerRepository;
    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationAccessGuard conversationAccessGuard;
    private final WorkspaceServiceClient workspaceServiceClient;

    public GetFollowStatusCommand(ThreadFollowerRepository threadFollowerRepository,
                                  MessageRepository messageRepository,
                                  ConversationRepository conversationRepository,
                                  ConversationAccessGuard conversationAccessGuard,
                                  WorkspaceServiceClient workspaceServiceClient) {
        this.threadFollowerRepository = threadFollowerRepository;
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
        this.conversationAccessGuard = conversationAccessGuard;
        this.workspaceServiceClient = workspaceServiceClient;
    }

    @Override
    @Transactional(readOnly = true)
    protected Boolean onExecute(GetFollowStatusInput input) {
        validateConversationMembership(input);
        validateThreadExists(input.threadId());

        boolean following = threadFollowerRepository.existsByThreadIdAndUserId(input.threadId(), input.userId());
        log.info("Follow status for user {} thread {}: {}", input.userId(), input.threadId(), following);
        return following;
    }

    private void validateConversationMembership(GetFollowStatusInput input) {
        ConversationEntity conversation = conversationRepository.findById(input.conversationId())
            .orElseThrow(() -> new NotFoundException("error.conversation.notFound"));

        if (conversation.getType() == ConversationTypeEnum.CHANNEL) {
            workspaceServiceClient.getWorkspaceMemberRole(conversation.getWorkspaceId(), input.userId());
        }
        conversationAccessGuard.ensureVisible(conversation, input.userId());
    }

    private void validateThreadExists(java.util.UUID threadId) {
        if (!messageRepository.existsById(threadId)) {
            throw new NotFoundException("error.message.notFound");
        }
    }
}
