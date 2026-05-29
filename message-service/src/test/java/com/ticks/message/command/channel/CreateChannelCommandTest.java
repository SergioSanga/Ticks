package com.ticks.message.command.channel;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.entity.ChannelMember;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateChannelCommandTest {

    @Mock
    private ChannelService channelService;

    @Mock
    private ChannelMapper channelMapper;

    private CreateChannelCommand command;

    @BeforeEach
    void setUp() {
        command = new CreateChannelCommand(channelService, channelMapper);
    }

    @Test
    void executeDelegatesCreateToChannelServiceAndStoresResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto(
                "  Engineering  ",
                "Team coordination",
                Channel.ChannelType.PUBLIC
        );
        ChannelResponseDto serviceResponse = new ChannelResponseDto(
                UUID.randomUUID(),
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC,
                creatorId,
                createdAt,
                createdAt
        );

        when(channelService.create(any(Channel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(channelMapper.toResponse(any(Channel.class))).thenReturn(serviceResponse);

        command.setInput(workspaceId, creatorId, request);
        command.execute();

        assertThat(command.getResponse()).isSameAs(serviceResponse);

        ArgumentCaptor<Channel> channelCaptor = ArgumentCaptor.forClass(Channel.class);
        verify(channelService).create(channelCaptor.capture());
        verify(channelMapper).toResponse(channelCaptor.getValue());

        Channel createdChannel = channelCaptor.getValue();
        assertThat(createdChannel.getWorkspaceId()).isEqualTo(workspaceId);
        assertThat(createdChannel.getName()).isEqualTo("Engineering");
        assertThat(createdChannel.getDescription()).isEqualTo("Team coordination");
        assertThat(createdChannel.getType()).isEqualTo(Channel.ChannelType.PUBLIC);
        assertThat(createdChannel.getCreatedBy()).isEqualTo(creatorId);
        assertThat(createdChannel.getMembers()).hasSize(1);

        ChannelMember creatorMember = createdChannel.getMembers().iterator().next();
        assertThat(creatorMember.getChannel()).isSameAs(createdChannel);
        assertThat(creatorMember.getUserId()).isEqualTo(creatorId);
    }
}
