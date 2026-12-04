package com.ticks.workspace.command.task;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.FindTaskByIdInput;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.service.TaskService;
import org.springframework.stereotype.Service;

@Service
public final class FindTaskByIdCommand extends AbstractCommand<FindTaskByIdInput, TaskResponseDto> {

    private final TaskService taskService;

    public FindTaskByIdCommand(TaskService taskService) {
        this.taskService = taskService;
    }

    @Override
    protected TaskResponseDto onExecute(FindTaskByIdInput input) {
        return taskService.findById(input.workspaceId(), input.taskId(), input.userId());
    }
}
