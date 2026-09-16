package com.ticks.message.service;

import com.ticks.message.constants.ConversationRoleEnum;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DefaultChannelServiceTest {
    @Mock ConversationRepository conversations;
    @Mock WorkspaceServiceClient workspaces;
    @InjectMocks DefaultChannelService service;

    @Test
    void createsPublicGeneralWithOwnerAndReusesItOnRetry() {
        var workspace = UUID.randomUUID();
        var owner = UUID.randomUUID();
        when(workspaces.getWorkspaceMemberRole(workspace, owner)).thenReturn("OWNER");
        when(conversations.findFirstByWorkspaceIdAndTypeAndNameIgnoreCaseAndDeletedFalse(
                workspace, ConversationTypeEnum.CHANNEL, "general")).thenReturn(Optional.empty());
        service.ensureCreated(workspace, owner);
        var captor = ArgumentCaptor.forClass(ConversationEntity.class);
        verify(conversations).saveAndFlush(captor.capture());
        var channel = captor.getValue();
        assertThat(channel.getName()).isEqualTo("general");
        assertThat(channel.getWorkspaceId()).isEqualTo(workspace);
        assertThat(channel.getVisibility()).isEqualTo(ChannelVisibilityEnum.PUBLIC);
        assertThat(channel.getDirectKey()).isEqualTo("general");
        when(conversations.findFirstByWorkspaceIdAndTypeAndNameIgnoreCaseAndDeletedFalse(
                workspace, ConversationTypeEnum.CHANNEL, "general")).thenReturn(Optional.of(channel));
        service.ensureCreated(workspace, owner);
        assertThat(channel.getMembers()).singleElement().satisfies(member -> {
            assertThat(member.getUserId()).isEqualTo(owner);
            assertThat(member.getRole()).isEqualTo(ConversationRoleEnum.OWNER);
        });
        verify(conversations, times(2)).saveAndFlush(channel);
    }

    @Test
    void rejectsNonOwnerBeforeChangingChannels() {
        when(workspaces.getWorkspaceMemberRole(any(), any())).thenReturn("MEMBER");
        assertThatThrownBy(() -> service.ensureCreated(UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(conversations);
    }
}
