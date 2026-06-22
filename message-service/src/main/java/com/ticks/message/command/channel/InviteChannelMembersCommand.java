package com.ticks.message.command.channel;

import com.ticks.message.command.CommandExecutor;
import com.ticks.message.command.input.InviteChannelMembersInput;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.response.InviteChannelMembersResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public final class InviteChannelMembersCommand extends CommandExecutor<InviteChannelMembersInput, InviteChannelMembersResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;
    private final MessageManager messageManager;

    public InviteChannelMembersCommand(ChannelService channelService, ChannelMapper channelMapper, MessageManager messageManager) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
        this.messageManager = messageManager;
    }

    @Override
    protected void preExecute(InviteChannelMembersInput input) {
        if (input.request().memberIds() == null || input.request().memberIds().isEmpty()) {
            throw new ForbiddenException(messageManager.getMessage("error.channel.atLeastOneMember"));
        }
        log.info("Inviting {} users to channel {} in workspace {}", input.request().memberIds().size(), input.channelId(), input.workspaceId());
    }

    @Override
    protected InviteChannelMembersResponseDto onExecute(InviteChannelMembersInput input) {
        ChannelDto channel = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());

        if (channel.type() == ChannelTypeEnum.PRIVATE) {
            String workspaceRole = channelService.getWorkspaceMemberRole(input.workspaceId(), input.userId());
            if (!channelService.canEditWorkspace(workspaceRole)) {
                throw new ForbiddenException(messageManager.getMessage("error.channel.privateInvite.forbidden"));
            }
        }

        if (!channel.memberUserIds().contains(input.userId())) {
            throw new ForbiddenException(messageManager.getMessage("error.channel.memberInvite.forbidden"));
        }


        List<UUID> alreadyMemberIds = new ArrayList<>();

        for (UUID memberId : input.request().memberIds()) {
            if (channel.memberUserIds().contains(memberId)) {
                alreadyMemberIds.add(memberId);
            } else {
                channelService.addChannelMember(input.workspaceId(), input.channelId(), memberId);
            }
        }

        ChannelDto updated = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());
        return new InviteChannelMembersResponseDto(channelMapper.toResponseFromDto(updated), alreadyMemberIds, updated.memberUserIds());
    }

    @Override
    protected void postExecute(InviteChannelMembersResponseDto output) {
        log.info("Invited {} users", output.alreadyMemberIds().size());
    }
}
