package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.command.input.InviteChannelMembersInput;
import com.ticks.message.dto.response.InviteChannelMembersResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.enums.WorkspaceRole;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public final class InviteChannelMembersCommand extends AbstractCommand<InviteChannelMembersInput, InviteChannelMembersResponseDto> {

    private final ChannelService channelService;
    private final ChannelMapper channelMapper;

    public InviteChannelMembersCommand(ChannelService channelService, ChannelMapper channelMapper) {
        this.channelService = channelService;
        this.channelMapper = channelMapper;
    }

    @Override
    protected InviteChannelMembersResponseDto onExecute(InviteChannelMembersInput input) {
        ChannelDto channel = channelService.getChannelWithMembersData(input.workspaceId(), input.channelId());

        if (channel.type() == Channel.ChannelType.PRIVATE && !isAdmin(input.workspaceRole())) {
            throw new ForbiddenChannelOperationException("Only workspace admins can invite users to private channels");
        }

        if (!channel.memberUserIds().contains(input.userId())) {
            throw new ForbiddenChannelOperationException("You must be a channel member to invite others");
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

    private boolean isAdmin(String workspaceRole) {
        if (workspaceRole == null || workspaceRole.isBlank()) {
            return false;
        }
        WorkspaceRole role = WorkspaceRole.valueOf(workspaceRole.trim().toUpperCase());
        return role == WorkspaceRole.OWNER || role == WorkspaceRole.ADMIN;
    }
}
