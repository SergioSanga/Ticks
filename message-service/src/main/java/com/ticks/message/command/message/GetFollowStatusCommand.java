package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.GetFollowStatusInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.ConversationAccessGuard;
import com.ticks.message.service.ThreadFollowerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class GetFollowStatusCommand extends CommandExecutor<GetFollowStatusInput, Boolean> {

    private final ThreadFollowerService threadFollowerService;
    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationAccessGuard conversationAccessGuard;
    private final WorkspaceServiceClient workspaceServiceClient;

    public GetFollowStatusCommand(ThreadFollowerService threadFollowerService,
                                  MessageRepository messageRepository,
                                  ConversationRepository conversationRepository,
                                  ConversationAccessGuard conversationAccessGuard,
                                  WorkspaceServiceClient workspaceServiceClient) {
        this.threadFollowerService = threadFollowerService;
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
        this.conversationAccessGuard = conversationAccessGuard;
        this.workspaceServiceClient = workspaceServiceClient;
    }

    @Override
    @Transactional(readOnly = true)
    protected Boolean onExecute(GetFollowStatusInput input) {
        validateConversationMembership(input);
        validateThreadExists(input);

        boolean following = threadFollowerService.isFollowing(input.threadId(), input.userId());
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

    private void validateThreadExists(GetFollowStatusInput input) {
        MessageEntity thread = messageRepository.findByIdAndConversation_Id(input.threadId(), input.conversationId())
            .orElseThrow(() -> new NotFoundException("error.message.notFound"));
        if (thread.getParent() != null) {
            throw new NotFoundException("error.message.notFound");
        }
    }
}
