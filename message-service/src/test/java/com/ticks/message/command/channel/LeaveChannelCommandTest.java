package com.ticks.message.command.channel;

import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.exception.CannotLeaveDefaultChannelException;
import com.ticks.message.exception.NotChannelMemberException;
import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaveChannelCommandTest {

    @Mock
    private ChannelService channelService;

    private LeaveChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new LeaveChannelCommand(channelService);
    }

    @Test
    void executeValidatesWithDtoThenRemovesMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), now, now,
                Set.of(userId)
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);

        command.setInput(workspaceId, channelId, userId);
        command.execute();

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
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), now, now,
                Set.of(userId)
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);

        command.setInput(workspaceId, channelId, userId);

        assertThatThrownBy(() -> command.execute())
                .isInstanceOf(CannotLeaveDefaultChannelException.class)
                .hasMessageContaining("Cannot leave the default channel");
    }

    @Test
    void executeThrowsWhenNotAMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), now, now,
                Set.of()
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);

        command.setInput(workspaceId, channelId, userId);

        assertThatThrownBy(() -> command.execute())
                .isInstanceOf(NotChannelMemberException.class)
                .hasMessageContaining("not a member");
    }
}
