package com.ticks.message.service;

import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.ConversationRoleEnum;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultChannelService {
    private final ConversationRepository conversations;
    private final WorkspaceServiceClient workspaces;

    public DefaultChannelService(ConversationRepository conversations, WorkspaceServiceClient workspaces) {
        this.conversations = conversations;
        this.workspaces = workspaces;
    }

    @Transactional
    public void ensureCreated(UUID workspaceId, UUID ownerId) {
        if (!"OWNER".equals(workspaces.getWorkspaceMemberRole(workspaceId, ownerId))) {
            throw new ForbiddenException("error.channel.edit.forbidden");
        }
        var channel = conversations.findByWorkspaceIdAndTypeAndDirectKeyAndDeletedFalse(
                workspaceId, ConversationTypeEnum.CHANNEL, ApiRoutes.DEFAULT_CHANNEL_NAME)
                .or(() -> conversations.findFirstByWorkspaceIdAndTypeAndNameIgnoreCaseAndDeletedFalse(
                        workspaceId, ConversationTypeEnum.CHANNEL, ApiRoutes.DEFAULT_CHANNEL_NAME))
                .orElseGet(() -> newChannel(workspaceId, ownerId));
        var owner = channel.getMembers().stream().filter(member -> ownerId.equals(member.getUserId()))
                .findFirst().orElseGet(() -> {
                    var member = new ConversationMemberEntity();
                    member.setConversation(channel);
                    member.setUserId(ownerId);
                    channel.getMembers().add(member);
                    return member;
                });
        owner.setRole(ConversationRoleEnum.OWNER);
        channel.setDirectKey(ApiRoutes.DEFAULT_CHANNEL_NAME);
        conversations.saveAndFlush(channel);
    }

    private ConversationEntity newChannel(UUID workspaceId, UUID ownerId) {
        var channel = new ConversationEntity();
        channel.setWorkspaceId(workspaceId);
        channel.setType(ConversationTypeEnum.CHANNEL);
        channel.setName(ApiRoutes.DEFAULT_CHANNEL_NAME);
        channel.setVisibility(ChannelVisibilityEnum.PUBLIC);
        channel.setCreatedBy(ownerId);
        return channel;
    }
}
