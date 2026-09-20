package com.ticks.workspace.command.task;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.FindAllTasksInput;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.service.TaskService;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public final class FindAllTasksCommand extends AbstractCommand<FindAllTasksInput, List<TaskResponseDto>> {

    private final TaskService taskService;

    public FindAllTasksCommand(TaskService taskService) {
        this.taskService = taskService;
    }

    @Override
    protected List<TaskResponseDto> onExecute(FindAllTasksInput input) {
        return taskService.findAll(input.workspaceId(), input.userId(), input.scope(), input.channelId());
    }
}
