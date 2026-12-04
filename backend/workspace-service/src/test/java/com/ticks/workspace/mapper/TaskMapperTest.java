package com.ticks.workspace.mapper;

import com.ticks.workspace.dto.response.TaskAssigneeDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.entity.TaskAssigneeEntity;
import com.ticks.workspace.entity.TaskEntity;
import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.enums.TaskPriority;
import com.ticks.workspace.enums.TaskStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TaskMapperTest {

    private final TaskMapper mapper = new TaskMapperImpl();

    @Test
    void toResponseMapsEntityToDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = new WorkspaceEntity("Team", "team", null, "CODE", userId) {
            @Override
            public UUID getId() { return workspaceId; }
        };
        TaskEntity entity = new TaskEntity(workspace, userId, "Implement login");
        entity.updateDescription("Auth feature");
        entity.changePriority(TaskPriority.HIGH);

        TaskResponseDto result = mapper.toResponse(entity);

        assertThat(result.id()).isNull();
        assertThat(result.workspaceId()).isEqualTo(workspaceId);
        assertThat(result.title()).isEqualTo("Implement login");
        assertThat(result.description()).isEqualTo("Auth feature");
        assertThat(result.priority()).isEqualTo(TaskPriority.HIGH);
        assertThat(result.status()).isEqualTo(TaskStatus.TODO);
        assertThat(result.createdBy()).isEqualTo(userId);
    }

    @Test
    void toAssigneeDtoMapsEntityToDto() {
        UUID assigneeId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceEntity workspace = new WorkspaceEntity("Team", "team", null, "CODE", userId) {
            @Override
            public UUID getId() { return UUID.randomUUID(); }
        };
        TaskEntity task = new TaskEntity(workspace, userId, "Task");
        TaskAssigneeEntity entity = new TaskAssigneeEntity(task, userId);

        TaskAssigneeDto result = mapper.toAssigneeDto(entity);

        assertThat(result.userId()).isEqualTo(userId);
    }
}
