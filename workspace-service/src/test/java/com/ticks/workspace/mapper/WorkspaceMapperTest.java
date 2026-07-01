package com.ticks.workspace.mapper;

import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.entity.WorkspaceEntity;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceMapperTest {

    private final WorkspaceMapper mapper = new WorkspaceMapperImpl();

    @Test
    void toResponseMapsEntityAndCountToDto() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity entity = new WorkspaceEntity("My Team", "my-team", "icon.png", "INV123", userId) {
            @Override
            public UUID getId() { return id; }
        };
        int count = 5;

        WorkspaceResponseDto result = mapper.toResponse(entity, count);

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.name()).isEqualTo("My Team");
        assertThat(result.slug()).isEqualTo("my-team");
        assertThat(result.icon()).isEqualTo("icon.png");
        assertThat(result.inviteCode()).isEqualTo("INV123");
        assertThat(result.createdBy()).isEqualTo(userId);
        assertThat(result.ownerId()).isEqualTo(userId);
        assertThat(result.memberCount()).isEqualTo(5);
    }
}
