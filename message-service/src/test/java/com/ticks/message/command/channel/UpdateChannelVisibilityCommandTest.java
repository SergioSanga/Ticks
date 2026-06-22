package com.ticks.message.command.channel;

import com.ticks.message.command.input.UpdateChannelVisibilityInput;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.request.ChannelVisibilityRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UpdateChannelVisibilityCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    @Mock
    private MessageManager messageManager;

    private UpdateChannelVisibilityCommand command;

    @BeforeEach
    void setUp() {
        command = new UpdateChannelVisibilityCommand(channelService, channelMapper, messageManager);
        lenient().when(messageManager.getMessage(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void executeUpdatesOnlyVisibilityAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        ChannelDto existingDto = new ChannelDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, userId, updatedAt, updatedAt, Set.of(userId)
        );
        ChannelDto updatedDto = new ChannelDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PRIVATE, userId, updatedAt, updatedAt, Set.of(userId)
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PRIVATE, userId, updatedAt, updatedAt
        );
        ChannelVisibilityRequestDto request = new ChannelVisibilityRequestDto(ChannelTypeEnum.PRIVATE);

        when(channelService.getWorkspaceMemberRole(workspaceId, userId)).thenReturn("ADMIN");
        when(channelService.canEditWorkspace("ADMIN")).thenReturn(true);
        when(channelService.get(workspaceId, channelId)).thenReturn(existingDto);
        when(channelService.update(eq(workspaceId), eq(channelId), any(ChannelDto.class))).thenReturn(updatedDto);
        when(channelMapper.toResponseFromDto(updatedDto)).thenReturn(expectedResponse);

        ChannelResponseDto result = command.execute(new UpdateChannelVisibilityInput(workspaceId, channelId, userId, request));

        assertThat(result).isSameAs(expectedResponse);

        ArgumentCaptor<ChannelDto> dtoCaptor = ArgumentCaptor.forClass(ChannelDto.class);
        verify(channelService).update(eq(workspaceId), eq(channelId), dtoCaptor.capture());
        verify(channelMapper).toResponseFromDto(updatedDto);

        ChannelDto composed = dtoCaptor.getValue();
        assertThat(composed.type()).isEqualTo(ChannelTypeEnum.PRIVATE);
        assertThat(composed.name()).isEqualTo("Engineering");
    }

    @Test
    void executeRejectsUnauthorizedRolesBeforeCallingService() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelVisibilityRequestDto request = new ChannelVisibilityRequestDto(ChannelTypeEnum.PRIVATE);

        when(channelService.getWorkspaceMemberRole(workspaceId, userId)).thenReturn("MEMBER");

        assertThatThrownBy(() -> command.execute(new UpdateChannelVisibilityInput(workspaceId, channelId, userId, request)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.channel.edit.forbidden");

        verify(channelService, never()).get(any(), any());
        verify(channelService, never()).update(any(), any(), any());
        verify(channelMapper, never()).toResponseFromDto(any(ChannelDto.class));
    }
}
