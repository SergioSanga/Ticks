package com.ticks.workspace.command.task;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.CreateTaskInput;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.service.TaskService;
import org.springframework.stereotype.Service;

@Service
public final class CreateTaskCommand extends AbstractCommand<CreateTaskInput, TaskResponseDto> {

    private final TaskService taskService;

    public CreateTaskCommand(TaskService taskService) {
        this.taskService = taskService;
    }

    @Override
    protected TaskResponseDto onExecute(CreateTaskInput input) {
        return taskService.create(input.request(), input.workspaceId(), input.userId());
    }
}
