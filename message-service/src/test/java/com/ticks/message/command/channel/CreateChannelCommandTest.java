package com.ticks.message.command.channel;

import com.ticks.message.command.input.CreateChannelInput;
import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import com.ticks.message.websocket.service.RealtimeEventPublisher;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    @Mock
    private RealtimeEventPublisher realtimeEventPublisher;

    private CreateChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new CreateChannelCommand(channelService, channelMapper, realtimeEventPublisher);
    }

    @Test
    void executeDelegatesCreateToChannelServiceAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto(
                "  Engineering  ", "Team coordination", ChannelVisibilityEnum.PUBLIC
        );
        ChannelDto serviceResult = new ChannelDto(
                UUID.randomUUID(), workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, creatorId, createdAt, createdAt, Set.of(creatorId)
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                serviceResult.id(), workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, creatorId, createdAt, createdAt
        );

        when(channelService.create(any(ChannelDto.class))).thenReturn(serviceResult);
        when(channelMapper.toResponseFromDto(serviceResult)).thenReturn(expectedResponse);

        ChannelResponseDto result = command.execute(new CreateChannelInput(workspaceId, creatorId, request));

        assertThat(result).isSameAs(expectedResponse);

        ArgumentCaptor<ChannelDto> dtoCaptor = ArgumentCaptor.forClass(ChannelDto.class);
        verify(channelService).create(dtoCaptor.capture());

        ChannelDto composed = dtoCaptor.getValue();
        assertThat(composed.workspaceId()).isEqualTo(workspaceId);
        assertThat(composed.name()).isEqualTo("Engineering");
        assertThat(composed.description()).isEqualTo("Team coordination");
        assertThat(composed.visibility()).isEqualTo(ChannelVisibilityEnum.PUBLIC);
        assertThat(composed.createdBy()).isEqualTo(creatorId);
        assertThat(composed.memberUserIds()).containsExactly(creatorId);
    }
}
