package com.ticks.message.command.channel;

import com.ticks.message.command.input.InviteChannelMembersInput;
import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.dto.request.InviteUsersToChannelRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.response.InviteChannelMembersResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InviteChannelMembersCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    private InviteChannelMembersCommand command;

    @BeforeEach
    void setUp() {
        command = new InviteChannelMembersCommand(channelService, channelMapper);
    }

    @Test
    void executeThrowsWhenMemberIdsIsNull() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        InviteUsersToChannelRequestDto request = new InviteUsersToChannelRequestDto(null);

        assertThatThrownBy(() -> command.execute(new InviteChannelMembersInput(workspaceId, channelId, userId, request)))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.channel.atLeastOneMember");
    }

    @Test
    void executeThrowsWhenMemberIdsIsEmpty() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        InviteUsersToChannelRequestDto request = new InviteUsersToChannelRequestDto(List.of());

        assertThatThrownBy(() -> command.execute(new InviteChannelMembersInput(workspaceId, channelId, userId, request)))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.channel.atLeastOneMember");
    }

    @Test
    void executeThrowsWhenPrivateChannelAndUserCannotEditWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID newMemberId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        InviteUsersToChannelRequestDto request = new InviteUsersToChannelRequestDto(List.of(newMemberId));
        ChannelDto channel = new ChannelDto(channelId, workspaceId, "Engineering", null,
            ChannelVisibilityEnum.PRIVATE, userId, now, now, Set.of(userId));

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(channel);
        when(channelService.getWorkspaceMemberRole(workspaceId, userId)).thenReturn("MEMBER");
        when(channelService.canEditWorkspace("MEMBER")).thenReturn(false);

        assertThatThrownBy(() -> command.execute(new InviteChannelMembersInput(workspaceId, channelId, userId, request)))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.channel.privateInvite.forbidden");
    }

    @Test
    void executeThrowsWhenUserIsNotChannelMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID newMemberId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        InviteUsersToChannelRequestDto request = new InviteUsersToChannelRequestDto(List.of(newMemberId));
        ChannelDto channel = new ChannelDto(channelId, workspaceId, "Engineering", null,
            ChannelVisibilityEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of(UUID.randomUUID()));

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(channel);

        assertThatThrownBy(() -> command.execute(new InviteChannelMembersInput(workspaceId, channelId, userId, request)))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.channel.memberInvite.forbidden");

        verify(channelService, never()).addChannelMember(workspaceId, channelId, newMemberId);
    }

    @Test
    void executeAddsNewMembersAndSkipsAlreadyMembers() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID existingMemberId = UUID.randomUUID();
        UUID newMemberId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        InviteUsersToChannelRequestDto request = new InviteUsersToChannelRequestDto(List.of(existingMemberId, newMemberId));

        ChannelDto channel = new ChannelDto(channelId, workspaceId, "Engineering", null,
            ChannelVisibilityEnum.PUBLIC, userId, now, now, Set.of(userId, existingMemberId));
        ChannelDto updated = new ChannelDto(channelId, workspaceId, "Engineering", null,
            ChannelVisibilityEnum.PUBLIC, userId, now, now, Set.of(userId, existingMemberId, newMemberId));
        ChannelResponseDto channelResponse = new ChannelResponseDto(channelId, workspaceId, "Engineering", null,
            ChannelVisibilityEnum.PUBLIC, userId, now, now);

        when(channelService.getChannelWithMembersData(workspaceId, channelId))
            .thenReturn(channel)
            .thenReturn(updated);
        when(channelMapper.toResponseFromDto(updated)).thenReturn(channelResponse);

        InviteChannelMembersResponseDto result = command.execute(
            new InviteChannelMembersInput(workspaceId, channelId, userId, request)
        );

        assertThat(result.alreadyMemberIds()).containsExactly(existingMemberId);
        assertThat(result.memberUserIds()).containsExactlyInAnyOrder(userId, existingMemberId, newMemberId);
        assertThat(result.channel()).isSameAs(channelResponse);
        verify(channelService).addChannelMember(workspaceId, channelId, newMemberId);
        verify(channelService, never()).addChannelMember(workspaceId, channelId, existingMemberId);
    }
}
