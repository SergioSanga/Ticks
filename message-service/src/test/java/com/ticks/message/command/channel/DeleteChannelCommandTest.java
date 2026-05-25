package com.ticks.message.command.channel;

import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DeleteChannelCommandTest {

    @Mock
    private ChannelService channelService;

    private DeleteChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new DeleteChannelCommand(channelService);
    }

    @Test
    void executeDelegatesDeleteToChannelService() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        command.setInput(workspaceId, channelId, userId, "ADMIN");
        command.execute();

        verify(channelService).delete(workspaceId, channelId, userId, "ADMIN");
    }
}
