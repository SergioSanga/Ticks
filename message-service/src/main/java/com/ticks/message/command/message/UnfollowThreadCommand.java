package com.ticks.message.command.message;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.UnfollowThreadInput;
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
public class UnfollowThreadCommand extends CommandExecutor<UnfollowThreadInput, Void> {

    private final ThreadFollowerService threadFollowerService;
    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationAccessGuard conversationAccessGuard;
    private final WorkspaceServiceClient workspaceServiceClient;

    public UnfollowThreadCommand(ThreadFollowerService threadFollowerService,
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
    protected void preExecute(UnfollowThreadInput input) {
        log.info("User {} unfollowing thread {} in conversation {}", input.userId(), input.threadId(), input.conversationId());
    }

    @Override
    @Transactional
    protected Void onExecute(UnfollowThreadInput input) {
        validateConversationMembership(input);
        validateThreadExists(input);
        threadFollowerService.unfollow(input.threadId(), input.userId(), input.conversationId());
        log.info("User {} unfollowed thread {}", input.userId(), input.threadId());
        return null;
    }

    private void validateConversationMembership(UnfollowThreadInput input) {
        ConversationEntity conversation = conversationRepository.findById(input.conversationId())
            .orElseThrow(() -> new NotFoundException("error.conversation.notFound"));

        if (conversation.getType() == ConversationTypeEnum.CHANNEL) {
            workspaceServiceClient.getWorkspaceMemberRole(conversation.getWorkspaceId(), input.userId());
        }
        conversationAccessGuard.ensureVisible(conversation, input.userId());
    }

    private void validateThreadExists(UnfollowThreadInput input) {
        MessageEntity thread = messageRepository.findByIdAndConversation_Id(input.threadId(), input.conversationId())
            .orElseThrow(() -> new NotFoundException("error.message.notFound"));
        if (thread.getParent() != null) {
            throw new NotFoundException("error.message.notFound");
        }
    }
}
