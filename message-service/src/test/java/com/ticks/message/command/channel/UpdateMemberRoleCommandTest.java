package com.ticks.message.command.channel;

import com.ticks.message.command.input.UpdateMemberRoleInput;
import com.ticks.message.dto.request.UpdateMemberRoleRequestDto;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.constants.ChannelRoleEnum;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateMemberRoleCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private MessageManager messageManager;

    private UpdateMemberRoleCommand command;

    @BeforeEach
    void setUp() {
        command = new UpdateMemberRoleCommand(channelService, messageManager);
        lenient().when(messageManager.getMessage(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void executeUpdatesRoleWhenRequesterIsOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        UpdateMemberRoleRequestDto request = new UpdateMemberRoleRequestDto(ChannelRoleEnum.ADMIN);

        ChannelMemberResponseDto expected = new ChannelMemberResponseDto(targetId, ChannelRoleEnum.ADMIN, now);

        when(channelService.getMemberChannelRole(workspaceId, channelId, ownerId)).thenReturn(ChannelRoleEnum.OWNER);
        when(channelService.updateMemberRole(workspaceId, channelId, targetId, ChannelRoleEnum.ADMIN)).thenReturn(expected);

        ChannelMemberResponseDto result = command.execute(
                new UpdateMemberRoleInput(workspaceId, channelId, ownerId, targetId, request));

        assertThat(result).isSameAs(expected);
        verify(channelService).getMemberChannelRole(workspaceId, channelId, ownerId);
        verify(channelService).updateMemberRole(workspaceId, channelId, targetId, ChannelRoleEnum.ADMIN);
    }

    @Test
    void executeThrowsForbiddenWhenRequesterIsNotOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UpdateMemberRoleRequestDto request = new UpdateMemberRoleRequestDto(ChannelRoleEnum.ADMIN);

        when(channelService.getMemberChannelRole(workspaceId, channelId, requesterId)).thenReturn(ChannelRoleEnum.MEMBER);

        assertThatThrownBy(() -> command.execute(
                new UpdateMemberRoleInput(workspaceId, channelId, requesterId, targetId, request)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("error.channel.role.forbidden");
    }
}
