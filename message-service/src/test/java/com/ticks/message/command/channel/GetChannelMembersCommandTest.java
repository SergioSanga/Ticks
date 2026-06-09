package com.ticks.message.command.channel;

import com.ticks.message.command.input.GetChannelMembersInput;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.service.ChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetChannelMembersCommandTest {

    @Mock
    private ChannelService channelService;

    private GetChannelMembersCommand command;

    @BeforeEach
    void setUp() {
        command = new GetChannelMembersCommand(channelService);
    }

    @Test
    void executeDelegatesToChannelServiceAndReturnsMembers() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelMemberResponseDto member = new ChannelMemberResponseDto(UUID.randomUUID(), null, null);
        List<ChannelMemberResponseDto> expected = List.of(member);

        when(channelService.getChannelMembers(workspaceId, channelId, userId)).thenReturn(expected);

        List<ChannelMemberResponseDto> result = command.execute(new GetChannelMembersInput(workspaceId, channelId, userId));

        assertThat(result).isSameAs(expected);
        verify(channelService).getChannelMembers(workspaceId, channelId, userId);
    }
}
