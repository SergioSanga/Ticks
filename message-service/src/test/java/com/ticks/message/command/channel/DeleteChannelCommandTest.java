package com.ticks.message.command.channel;

import com.ticks.message.command.input.DeleteChannelInput;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeleteChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private MessageManager messageManager;

    private DeleteChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new DeleteChannelCommand(channelService, messageManager);
        lenient().when(messageManager.getMessage(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void executeDelegatesDeleteToChannelService() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ChannelDto dto = new ChannelDto(channelId, workspaceId, "Engineering", null, ChannelTypeEnum.PUBLIC, userId, null, null, Set.of(userId));
        when(channelService.getWorkspaceMemberRole(workspaceId, userId)).thenReturn("ADMIN");
        when(channelService.canEditWorkspace("ADMIN")).thenReturn(true);
        when(channelService.get(workspaceId, channelId)).thenReturn(dto);
        command.execute(new DeleteChannelInput(workspaceId, channelId, userId));

        verify(channelService).delete(workspaceId, channelId);
    }

    @Test
    void executeRejectsUnauthorizedRolesBeforeCallingService() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(channelService.getWorkspaceMemberRole(workspaceId, userId)).thenReturn("MEMBER");

        assertThatThrownBy(() -> command.execute(new DeleteChannelInput(workspaceId, channelId, userId)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.channel.delete.forbidden");

        verify(channelService, never()).delete(any(), any());
    }
}
