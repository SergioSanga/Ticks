package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.CannotLeaveDefaultChannelException;
import com.ticks.message.exception.NotChannelMemberException;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class LeaveChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID channelId;

    private UUID userId;

    public LeaveChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    public void setInput(UUID workspaceId, UUID channelId, UUID userId) {
        this.workspaceId = workspaceId;
        this.channelId = channelId;
        this.userId = userId;
    }

    @Override
    protected void preExecute() {
        log.info("User {} leaving channel {} in workspace {}", userId, channelId, workspaceId);
    }

    @Override
    protected void onExecute() {
        ChannelDto dto = channelService.getChannelWithMembersData(workspaceId, channelId);

        if (ApiRoutes.DEFAULT_CHANNEL_NAME.equalsIgnoreCase(dto.name())) {
            log.warn("User {} attempted to leave the default channel {} in workspace {}", userId, channelId, workspaceId);
            throw new CannotLeaveDefaultChannelException("Cannot leave the default channel");
        }

        if (!dto.memberUserIds().contains(userId)) {
            log.warn("User {} attempted to leave channel {} but is not a member", userId, channelId);
            throw new NotChannelMemberException("User is not a member of this channel");
        }

        channelService.removeChannelMember(workspaceId, channelId, userId);
    }

    @Override
    protected void postExecute() {
        log.info("User {} left channel {} in workspace {}", userId, channelId, workspaceId);
    }
}
