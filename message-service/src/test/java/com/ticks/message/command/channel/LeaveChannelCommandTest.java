package com.ticks.message.command.channel;

import com.ticks.message.command.input.LeaveChannelInput;
import com.ticks.message.constants.ChannelRoleEnum;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.request.LeaveChannelRequestDto;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private MessageManager messageManager;

    private LeaveChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new LeaveChannelCommand(channelService, messageManager);
        lenient().when(messageManager.getMessage(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void executeValidatesWithDtoThenRemovesMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of(userId)
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);
        when(channelService.getMemberChannelRole(workspaceId, channelId, userId)).thenReturn(ChannelRoleEnum.MEMBER);

        command.execute(new LeaveChannelInput(workspaceId, channelId, userId));

        verify(channelService).removeChannelMember(workspaceId, channelId, userId);
    }

    @Test
    void executeThrowsWhenLeavingDefaultChannel() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "general", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of(userId)
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);

        assertThatThrownBy(() -> command.execute(new LeaveChannelInput(workspaceId, channelId, userId)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("error.channel.cannotLeaveDefault");
    }

    @Test
    void executeThrowsWhenNotAMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of()
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);

        assertThatThrownBy(() -> command.execute(new LeaveChannelInput(workspaceId, channelId, userId)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("error.channel.notMember");
    }

    @Test
    void executeThrowsWhenSoleOwnerAndNoTransfer() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of(userId)
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);
        when(channelService.getMemberChannelRole(workspaceId, channelId, userId)).thenReturn(ChannelRoleEnum.OWNER);
        when(channelService.countChannelOwners(workspaceId, channelId)).thenReturn(1L);

        assertThatThrownBy(() -> command.execute(new LeaveChannelInput(workspaceId, channelId, userId)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("error.channel.cannotLeave.onlyOwner");
    }

    @Test
    void executeTransfersOwnershipWhenSoleOwnerProvidesNewOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID newOwnerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of(userId, newOwnerId)
        );
        LeaveChannelRequestDto request = new LeaveChannelRequestDto(newOwnerId);
        ChannelMemberResponseDto promoted = new ChannelMemberResponseDto(newOwnerId, ChannelRoleEnum.OWNER, null);

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);
        when(channelService.getMemberChannelRole(workspaceId, channelId, userId)).thenReturn(ChannelRoleEnum.OWNER);
        when(channelService.countChannelOwners(workspaceId, channelId)).thenReturn(1L);
        when(channelService.updateMemberRole(workspaceId, channelId, newOwnerId, ChannelRoleEnum.OWNER)).thenReturn(promoted);

        command.execute(new LeaveChannelInput(workspaceId, channelId, userId, request));

        verify(channelService).updateMemberRole(workspaceId, channelId, newOwnerId, ChannelRoleEnum.OWNER);
        verify(channelService).removeChannelMember(workspaceId, channelId, userId);
    }

    @Test
    void executeAllowsLeaveWhenMultipleOwnersExist() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of(userId)
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);
        when(channelService.getMemberChannelRole(workspaceId, channelId, userId)).thenReturn(ChannelRoleEnum.OWNER);
        when(channelService.countChannelOwners(workspaceId, channelId)).thenReturn(2L);

        command.execute(new LeaveChannelInput(workspaceId, channelId, userId));

        verify(channelService).removeChannelMember(workspaceId, channelId, userId);
        verifyNoMoreInteractions(channelService);
    }

    @Test
    void executeAllowsLeaveWhenNonOwner() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of(userId)
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);
        when(channelService.getMemberChannelRole(workspaceId, channelId, userId)).thenReturn(ChannelRoleEnum.MEMBER);

        command.execute(new LeaveChannelInput(workspaceId, channelId, userId));

        verify(channelService).removeChannelMember(workspaceId, channelId, userId);
    }
}
