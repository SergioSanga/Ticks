package com.ticks.message.command.channel;

import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateChannelCommandTest {

    @Mock
    private ChannelService channelService;

    private UpdateChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new UpdateChannelCommand(channelService);
    }

    @Test
    void executeDelegatesUpdateToChannelServiceAndStoresResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        ChannelUpdateRequestDto request = new ChannelUpdateRequestDto(
                "Product",
                "Product planning",
                Channel.ChannelType.PRIVATE
        );
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Product",
                "Product planning",
                Channel.ChannelType.PRIVATE,
                userId,
                updatedAt,
                updatedAt
        );

        when(channelService.update(workspaceId, channelId, userId, "ADMIN", request)).thenReturn(serviceResponse);

        command.setInput(workspaceId, channelId, userId, "ADMIN", request);
        command.execute();

        assertThat(command.getResponse()).isSameAs(serviceResponse);
        verify(channelService).update(workspaceId, channelId, userId, "ADMIN", request);
    }
}
