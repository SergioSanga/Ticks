package com.ticks.workspace.command.task;

import com.ticks.workspace.command.input.FindAllTasksInput;
import com.ticks.workspace.enums.TaskScope;
import com.ticks.workspace.service.TaskService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FindAllTasksCommandTest {
    @Test
    void forwardsChannelFilterWithExistingWorkspaceAndScope() {
        TaskService service = mock(TaskService.class);
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        when(service.findAll(workspaceId, userId, TaskScope.ALL, channelId)).thenReturn(List.of());

        assertThat(new FindAllTasksCommand(service).execute(
                new FindAllTasksInput(workspaceId, userId, TaskScope.ALL, channelId))).isEmpty();
        verify(service).findAll(workspaceId, userId, TaskScope.ALL, channelId);
    }
}
