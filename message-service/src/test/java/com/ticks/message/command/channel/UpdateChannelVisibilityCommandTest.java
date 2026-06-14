package com.ticks.message.command.channel;

import com.ticks.message.command.input.UpdateChannelVisibilityInput;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.request.ChannelVisibilityRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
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
import java.util.Set;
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

        when(channelService.get(workspaceId, channelId)).thenReturn(existingDto);
        when(channelService.update(eq(workspaceId), eq(channelId), any(ChannelDto.class))).thenReturn(updatedDto);
        when(channelMapper.toResponseFromDto(updatedDto)).thenReturn(expectedResponse);

        ChannelResponseDto result = command.execute(new UpdateChannelVisibilityInput(workspaceId, channelId, userId, "ADMIN", request));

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

        assertThatThrownBy(() -> command.execute(new UpdateChannelVisibilityInput(workspaceId, channelId, userId, "MEMBER", request)))
                .isInstanceOf(ForbiddenChannelOperationException.class)
                .hasMessageContaining("permission");

        verify(channelService, never()).get(any(), any());
        verify(channelService, never()).update(any(), any(), any());
        verify(channelMapper, never()).toResponseFromDto(any(ChannelDto.class));
    }
}
