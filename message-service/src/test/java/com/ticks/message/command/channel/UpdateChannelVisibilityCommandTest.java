package com.ticks.message.command.channel;

import com.ticks.message.command.input.UpdateChannelVisibilityInput;
import com.ticks.message.dto.request.ChannelVisibilityRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateChannelVisibilityCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    private UpdateChannelVisibilityCommand command;

    @BeforeEach
    void setUp() {
        command = new UpdateChannelVisibilityCommand(channelService, channelMapper);
    }

    @Test
    void executeUpdatesOnlyVisibilityAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        Channel existingChannel = new Channel();
        existingChannel.setId(channelId);
        existingChannel.setWorkspaceId(workspaceId);
        existingChannel.setName("Engineering");
        existingChannel.setDescription("Team coordination");
        existingChannel.setType(Channel.ChannelType.PUBLIC);
        existingChannel.setCreatedBy(userId);
        Channel updatedChannel = new Channel();
        updatedChannel.setId(channelId);
        updatedChannel.setWorkspaceId(workspaceId);
        updatedChannel.setName("Engineering");
        updatedChannel.setDescription("Team coordination");
        updatedChannel.setType(Channel.ChannelType.PRIVATE);
        updatedChannel.setCreatedBy(userId);
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PRIVATE, userId, updatedAt, updatedAt
        );
        ChannelVisibilityRequestDto request = new ChannelVisibilityRequestDto(Channel.ChannelType.PRIVATE);

        when(channelService.get(workspaceId, channelId)).thenReturn(existingChannel);
        when(channelService.update(workspaceId, channelId, existingChannel)).thenReturn(updatedChannel);
        when(channelMapper.toResponse(updatedChannel)).thenReturn(serviceResponse);

        ChannelResponseDto result = command.execute(new UpdateChannelVisibilityInput(workspaceId, channelId, userId, "ADMIN", request));

        assertThat(result).isSameAs(serviceResponse);

        ArgumentCaptor<Channel> channelCaptor = ArgumentCaptor.forClass(Channel.class);
        verify(channelService).get(workspaceId, channelId);
        verify(channelService).update(eq(workspaceId), eq(channelId), channelCaptor.capture());
        verify(channelMapper).toResponse(updatedChannel);

        Channel composedChannel = channelCaptor.getValue();
        assertThat(composedChannel.getType()).isEqualTo(Channel.ChannelType.PRIVATE);
        assertThat(composedChannel.getName()).isEqualTo("Engineering");
    }

    @Test
    void executeRejectsUnauthorizedRolesBeforeCallingService() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelVisibilityRequestDto request = new ChannelVisibilityRequestDto(Channel.ChannelType.PRIVATE);

        assertThatThrownBy(() -> command.execute(new UpdateChannelVisibilityInput(workspaceId, channelId, userId, "MEMBER", request)))
                .isInstanceOf(ForbiddenChannelOperationException.class)
                .hasMessageContaining("permission");

        verify(channelService, never()).get(any(), any());
        verify(channelService, never()).update(any(), any(), any());
        verify(channelMapper, never()).toResponse(any(Channel.class));
    }
}
