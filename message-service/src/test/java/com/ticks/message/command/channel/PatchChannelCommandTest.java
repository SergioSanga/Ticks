package com.ticks.message.command.channel;

import com.ticks.message.dto.request.ChannelPatchRequestDto;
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
import org.springframework.web.server.ResponseStatusException;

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
class PatchChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    private PatchChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new PatchChannelCommand(channelService, channelMapper);
    }

    @Test
    void executeUpdatesOnlyProvidedFieldsAndReturnsResponse() {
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
        Channel patchedChannel = new Channel();
        patchedChannel.setId(channelId);
        patchedChannel.setWorkspaceId(workspaceId);
        patchedChannel.setName("Product");
        patchedChannel.setDescription("Team coordination");
        patchedChannel.setType(Channel.ChannelType.PUBLIC);
        patchedChannel.setCreatedBy(userId);
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Product",
                "Team coordination",
                Channel.ChannelType.PUBLIC,
                userId,
                updatedAt,
                updatedAt
        );
        ChannelPatchRequestDto request = new ChannelPatchRequestDto(
                "  Product  ",
                null,
                null
        );

        when(channelService.get(workspaceId, channelId)).thenReturn(existingChannel);
        when(channelService.update(workspaceId, channelId, existingChannel)).thenReturn(patchedChannel);
        when(channelMapper.toResponse(patchedChannel)).thenReturn(serviceResponse);

        command.setInput(workspaceId, channelId, userId, "ADMIN", request);
        command.execute();

        assertThat(command.getResponse()).isSameAs(serviceResponse);

        ArgumentCaptor<Channel> channelCaptor = ArgumentCaptor.forClass(Channel.class);
        verify(channelService).get(workspaceId, channelId);
        verify(channelService).update(eq(workspaceId), eq(channelId), channelCaptor.capture());
        verify(channelMapper).toResponse(patchedChannel);

        Channel composedChannel = channelCaptor.getValue();
        assertThat(composedChannel.getName()).isEqualTo("Product");
        assertThat(composedChannel.getDescription()).isEqualTo("Team coordination");
        assertThat(composedChannel.getType()).isEqualTo(Channel.ChannelType.PUBLIC);
    }

    @Test
    void executeRejectsWhenNoPatchFieldsAreProvided() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelPatchRequestDto request = new ChannelPatchRequestDto(null, null, null);

        command.setInput(workspaceId, channelId, userId, "ADMIN", request);

        assertThatThrownBy(command::execute)
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("At least one field must be provided");

        verify(channelService, never()).get(any(), any());
        verify(channelService, never()).update(any(), any(), any());
        verify(channelMapper, never()).toResponse(any(Channel.class));
    }

    @Test
    void executeRejectsUnauthorizedRolesBeforeCallingService() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelPatchRequestDto request = new ChannelPatchRequestDto("Product", null, null);

        command.setInput(workspaceId, channelId, userId, "MEMBER", request);

        assertThatThrownBy(command::execute)
                .isInstanceOf(ForbiddenChannelOperationException.class)
                .hasMessageContaining("permission");

        verify(channelService, never()).get(any(), any());
        verify(channelService, never()).update(any(), any(), any());
        verify(channelMapper, never()).toResponse(any(Channel.class));
    }
}
