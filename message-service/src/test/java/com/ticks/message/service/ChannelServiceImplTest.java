package com.ticks.message.service;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.entity.ChannelMember;
import com.ticks.message.exception.DuplicateChannelNameException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.repository.AuditManager;
import com.ticks.message.repository.ChannelRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChannelServiceImplTest {

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private ChannelMapper channelMapper;

    @Mock
    private AuditManager auditManager;

    private ChannelServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ChannelServiceImpl(channelRepository, channelMapper, auditManager);
    }

    @Test
    void createSavesChannelWithCreatorMemberAndReturnsMappedResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto(
                "  Engineering  ",
                "Team coordination",
                Channel.ChannelType.PRIVATE
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PRIVATE,
                creatorId,
                createdAt,
                createdAt
        );

        when(channelRepository.existsByWorkspaceIdAndNameIgnoreCase(workspaceId, "Engineering"))
                .thenReturn(false);
        when(auditManager.audit(any(Channel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(channelRepository.save(any(Channel.class))).thenAnswer(invocation -> {
            Channel channel = invocation.getArgument(0);
            channel.setId(channelId);
            channel.setCreatedAt(createdAt);
            channel.setUpdatedAt(createdAt);
            return channel;
        });
        when(channelMapper.toResponse(any(Channel.class))).thenReturn(expectedResponse);

        ChannelResponseDto response = service.create(workspaceId, creatorId, request);

        assertThat(response).isSameAs(expectedResponse);

        ArgumentCaptor<Channel> channelCaptor = ArgumentCaptor.forClass(Channel.class);
        verify(auditManager).audit(channelCaptor.capture());
        verify(channelRepository).save(channelCaptor.getValue());
        verify(channelMapper).toResponse(channelCaptor.getValue());

        Channel savedChannel = channelCaptor.getValue();
        assertThat(savedChannel.getWorkspaceId()).isEqualTo(workspaceId);
        assertThat(savedChannel.getName()).isEqualTo("Engineering");
        assertThat(savedChannel.getDescription()).isEqualTo("Team coordination");
        assertThat(savedChannel.getType()).isEqualTo(Channel.ChannelType.PRIVATE);
        assertThat(savedChannel.getCreatedBy()).isEqualTo(creatorId);
        assertThat(savedChannel.getMembers()).hasSize(1);

        ChannelMember creatorMember = savedChannel.getMembers().iterator().next();
        assertThat(creatorMember.getChannel()).isSameAs(savedChannel);
        assertThat(creatorMember.getUserId()).isEqualTo(creatorId);
    }

    @Test
    void createThrowsWhenChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto(
                "  Engineering  ",
                "Team coordination",
                Channel.ChannelType.PUBLIC
        );

        when(channelRepository.existsByWorkspaceIdAndNameIgnoreCase(workspaceId, "Engineering"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(workspaceId, creatorId, request))
                .isInstanceOf(DuplicateChannelNameException.class)
                .hasMessageContaining("Channel name already exists");

        verify(channelRepository, never()).save(any(Channel.class));
        verify(auditManager, never()).audit(any(Channel.class));
        verify(channelMapper, never()).toResponse(any(Channel.class));
    }
}
