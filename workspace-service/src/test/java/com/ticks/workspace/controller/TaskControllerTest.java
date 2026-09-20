package com.ticks.workspace.controller;

import com.ticks.workspace.command.input.CreateTaskInput;
import com.ticks.workspace.command.input.FindAllTasksInput;
import com.ticks.workspace.enums.TaskScope;
import com.ticks.workspace.command.task.CreateTaskCommand;
import com.ticks.workspace.command.task.DeleteTaskCommand;
import com.ticks.workspace.command.task.FindAllTasksCommand;
import com.ticks.workspace.command.task.FindTaskByIdCommand;
import com.ticks.workspace.command.task.UpdateTaskCommand;
import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.response.TaskAssigneeDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.enums.TaskPriority;
import com.ticks.workspace.enums.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskControllerTest {

    @Mock
    private CreateTaskCommand createTaskCommand;
    @Mock
    private FindAllTasksCommand findAllTasksCommand;
    @Mock
    private FindTaskByIdCommand findTaskByIdCommand;
    @Mock
    private UpdateTaskCommand updateTaskCommand;
    @Mock
    private DeleteTaskCommand deleteTaskCommand;

    private TaskController controller;

    @BeforeEach
    void setUp() {
        controller = new TaskController(createTaskCommand, findAllTasksCommand, findTaskByIdCommand, updateTaskCommand, deleteTaskCommand);
    }

    @Test
    void createExecutesCommandAndReturnsCreatedResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CreateTaskRequestDto request = new CreateTaskRequestDto(
                "SYN-128", "Implement login", "Description", TaskPriority.HIGH,
                LocalDate.now(), null, null, null
        );
        TaskResponseDto commandResponse = new TaskResponseDto(
                UUID.randomUUID(), "SYN-128", workspaceId, "Implement login", "Description",
                TaskStatus.TODO, TaskPriority.HIGH, LocalDate.now(), null,
                userId, "johndoe", "John Doe", null, null,
                List.of(), LocalDateTime.now(), LocalDateTime.now()
        );

        when(createTaskCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<TaskResponseDto> response = controller.create(workspaceId, request, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(createTaskCommand).execute(new CreateTaskInput(workspaceId, userId, request));
    }
    @Test
    void findAllForwardsWorkspaceChannelAndScope() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        when(findAllTasksCommand.execute(any())).thenReturn(List.of());

        assertThat(controller.findAll(channelId, workspaceId, "PARTICIPATING", userId).getBody()).isEmpty();
        verify(findAllTasksCommand).execute(new FindAllTasksInput(workspaceId, userId, TaskScope.PARTICIPATING, channelId));
    }

    @Test
    void findAllWithoutChannelPreservesWorkspaceListing() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(findAllTasksCommand.execute(any())).thenReturn(List.of());

        assertThat(controller.findAll(null, workspaceId, null, userId).getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(findAllTasksCommand).execute(new FindAllTasksInput(workspaceId, userId, TaskScope.ALL, null));
    }

}
