package com.ticks.message.command.channel;

import com.ticks.message.command.input.SetFavoriteChannelInput;
import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SetFavoriteChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    private SetFavoriteChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new SetFavoriteChannelCommand(channelService, channelMapper);
    }

    @Test
    void executeSetsFavoriteAndReturnsUpdatedChannel() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto channelDto = new ChannelDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, userId, now, now, Set.of(), true
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, userId, now, now
        );

        when(channelService.getVisible(workspaceId, channelId, userId)).thenReturn(channelDto);
        when(channelMapper.toResponseFromDto(channelDto)).thenReturn(expectedResponse);

        ChannelResponseDto result = command.execute(new SetFavoriteChannelInput(workspaceId, channelId, userId, true));

        assertThat(result).isSameAs(expectedResponse);
        verify(channelService).setFavorite(workspaceId, channelId, userId, true);
        verify(channelService).getVisible(workspaceId, channelId, userId);
        verify(channelMapper).toResponseFromDto(channelDto);
    }

    @Test
    void executeUnfavoriteAndReturnsUpdatedChannel() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelDto channelDto = new ChannelDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, userId, now, now, Set.of(), false
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, userId, now, now
        );

        when(channelService.getVisible(workspaceId, channelId, userId)).thenReturn(channelDto);
        when(channelMapper.toResponseFromDto(channelDto)).thenReturn(expectedResponse);

        ChannelResponseDto result = command.execute(new SetFavoriteChannelInput(workspaceId, channelId, userId, false));

        assertThat(result).isSameAs(expectedResponse);
        verify(channelService).setFavorite(workspaceId, channelId, userId, false);
        verify(channelService).getVisible(workspaceId, channelId, userId);
        verify(channelMapper).toResponseFromDto(channelDto);
    }
}
