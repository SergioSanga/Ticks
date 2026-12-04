package com.ticks.workspace.command.task;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.UpdateTaskInput;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.service.TaskService;
import org.springframework.stereotype.Service;

@Service
public final class UpdateTaskCommand extends AbstractCommand<UpdateTaskInput, TaskResponseDto> {

    private final TaskService taskService;

    public UpdateTaskCommand(TaskService taskService) {
        this.taskService = taskService;
    }

    @Override
    protected TaskResponseDto onExecute(UpdateTaskInput input) {
        return taskService.update(input.request(), input.workspaceId(), input.taskId(), input.userId());
    }
}
