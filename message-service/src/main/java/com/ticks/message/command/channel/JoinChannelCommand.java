package com.ticks.message.command.channel;

import com.ticks.message.command.AbstractCommand;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.exception.AlreadyChannelMemberException;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class JoinChannelCommand extends AbstractCommand {

    private final ChannelService channelService;

    private UUID workspaceId;

    private UUID channelId;

    private UUID userId;

    private ChannelResponseDto response;

    public JoinChannelCommand(ChannelService channelService) {
        this.channelService = channelService;
    }

    public void setInput(UUID workspaceId, UUID channelId, UUID userId) {
        this.workspaceId = workspaceId;
        this.channelId = channelId;
        this.userId = userId;
    }

    public ChannelResponseDto getResponse() {
        return response;
    }

    @Override
    protected void preExecute() {
        log.info("User {} joining channel {} in workspace {}", userId, channelId, workspaceId);
    }

    @Override
    protected void onExecute() {
        ChannelDto dto = channelService.getChannelWithMembersData(workspaceId, channelId);

        if (dto.type() != Channel.ChannelType.PUBLIC) {
            log.warn("User {} attempted to join private channel {} in workspace {}", userId, channelId, workspaceId);
            throw new ForbiddenChannelOperationException("Only public channels can be joined directly");
        }

        if (dto.memberUserIds().contains(userId)) {
            log.warn("User {} attempted to join channel {} but is already a member", userId, channelId);
            throw new AlreadyChannelMemberException("User is already a member of this channel");
        }

        response = channelService.addChannelMember(workspaceId, channelId, userId);
    }

    @Override
    protected void postExecute() {
        log.info("User {} joined channel {} in workspace {}", userId, response.id(), workspaceId);
    }
}
