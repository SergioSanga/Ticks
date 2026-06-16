package com.ticks.message.command.channel;

import com.ticks.message.command.input.JoinChannelInput;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.ConflictException;
import com.ticks.message.exception.ForbiddenException;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JoinChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private MessageManager messageManager;

    private JoinChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new JoinChannelCommand(channelService, messageManager);
        lenient().when(messageManager.getMessage(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void executeValidatesWithDtoThenAddsMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of()
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);
        when(channelService.addChannelMember(workspaceId, channelId, userId)).thenReturn(expectedResponse);

        ChannelResponseDto result = command.execute(new JoinChannelInput(workspaceId, channelId, userId));

        assertThat(result).isSameAs(expectedResponse);
        verify(channelService).addChannelMember(workspaceId, channelId, userId);
    }

    @Test
    void executeThrowsWhenChannelIsPrivate() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PRIVATE, UUID.randomUUID(), now, now, Set.of()
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);

        assertThatThrownBy(() -> command.execute(new JoinChannelInput(workspaceId, channelId, userId)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.channel.publicOnly");
    }

    @Test
    void executeThrowsWhenAlreadyMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto dto = new ChannelDto(
                channelId, workspaceId, "engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), now, now, Set.of(userId)
        );

        when(channelService.getChannelWithMembersData(workspaceId, channelId)).thenReturn(dto);

        assertThatThrownBy(() -> command.execute(new JoinChannelInput(workspaceId, channelId, userId)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.channel.alreadyMember");
    }
}
