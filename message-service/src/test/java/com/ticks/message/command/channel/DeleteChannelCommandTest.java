package com.ticks.message.command.channel;

import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DeleteChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    private DeleteChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new DeleteChannelCommand(channelService, channelMapper);
    }

    @Test
    void executeDelegatesDeleteToChannelService() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        command.setInput(workspaceId, channelId, userId, "ADMIN");
        command.execute();

        verify(channelService).delete(workspaceId, channelId);
    }

    @Test
    void executeRejectsUnauthorizedRolesBeforeCallingService() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        command.setInput(workspaceId, channelId, userId, "MEMBER");

        assertThatThrownBy(command::execute)
                .isInstanceOf(ForbiddenChannelOperationException.class)
                .hasMessageContaining("permission");

        verify(channelService, never()).delete(any(), any());
    }
}
