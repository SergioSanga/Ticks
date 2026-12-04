package com.ticks.workspace.command.task;

import com.ticks.workspace.command.input.CreateTaskInput;
import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.response.TaskAssigneeDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.enums.TaskPriority;
import com.ticks.workspace.enums.TaskStatus;
import com.ticks.workspace.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateTaskCommandTest {

    @Mock
    private TaskService taskService;

    private CreateTaskCommand command;

    @BeforeEach
    void setUp() {
        command = new CreateTaskCommand(taskService);
    }

    @Test
    void executeDelegatesToTaskServiceAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CreateTaskRequestDto request = new CreateTaskRequestDto(
                "SYN-128", "Implement login", "Description", TaskPriority.HIGH,
                LocalDate.now(), null, null, null
        );
        TaskResponseDto expected = new TaskResponseDto(
                UUID.randomUUID(), "SYN-128", workspaceId, "Implement login", "Description",
                TaskStatus.TODO, TaskPriority.HIGH, LocalDate.now(), null,
                userId, "johndoe", "John Doe", null, null,
                List.of(), LocalDateTime.now(), LocalDateTime.now()
        );

        when(taskService.create(request, workspaceId, userId)).thenReturn(expected);

        TaskResponseDto result = command.execute(new CreateTaskInput(workspaceId, userId, request));

        assertThat(result).isSameAs(expected);
        verify(taskService).create(request, workspaceId, userId);
    }
}
