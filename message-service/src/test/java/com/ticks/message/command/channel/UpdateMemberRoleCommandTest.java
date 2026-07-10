package com.ticks.message.command.channel;

import com.ticks.message.command.input.UpdateMemberRoleInput;
import com.ticks.message.dto.request.UpdateMemberRoleRequestDto;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.constants.ConversationRoleEnum;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateMemberRoleCommandTest {

    @Mock
    private ChannelService channelService;

    private UpdateMemberRoleCommand command;

    @BeforeEach
    void setUp() {
        command = new UpdateMemberRoleCommand(channelService);
    }

    @Test
    void executeUpdatesRoleWhenRequesterIsOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        UpdateMemberRoleRequestDto request = new UpdateMemberRoleRequestDto(ConversationRoleEnum.ADMIN);

        ChannelMemberResponseDto expected = new ChannelMemberResponseDto(targetId, ConversationRoleEnum.ADMIN, now);

        when(channelService.getMemberChannelRole(workspaceId, channelId, ownerId)).thenReturn(ConversationRoleEnum.OWNER);
        when(channelService.updateMemberRole(workspaceId, channelId, targetId, ConversationRoleEnum.ADMIN)).thenReturn(expected);

        ChannelMemberResponseDto result = command.execute(
                new UpdateMemberRoleInput(workspaceId, channelId, ownerId, targetId, request));

        assertThat(result).isSameAs(expected);
        verify(channelService).getMemberChannelRole(workspaceId, channelId, ownerId);
        verify(channelService).updateMemberRole(workspaceId, channelId, targetId, ConversationRoleEnum.ADMIN);
    }

    @Test
    void executeThrowsForbiddenWhenRequesterIsNotOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UpdateMemberRoleRequestDto request = new UpdateMemberRoleRequestDto(ConversationRoleEnum.ADMIN);

        when(channelService.getMemberChannelRole(workspaceId, channelId, requesterId)).thenReturn(ConversationRoleEnum.MEMBER);

        assertThatThrownBy(() -> command.execute(
                new UpdateMemberRoleInput(workspaceId, channelId, requesterId, targetId, request)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("error.channel.role.forbidden");
    }
}
