package com.ticks.workspace.command.task;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.DeleteTaskInput;
import com.ticks.workspace.service.TaskService;
import org.springframework.stereotype.Service;

@Service
public final class DeleteTaskCommand extends AbstractCommand<DeleteTaskInput, Void> {

    private final TaskService taskService;

    public DeleteTaskCommand(TaskService taskService) {
        this.taskService = taskService;
    }

    @Override
    protected Void onExecute(DeleteTaskInput input) {
        taskService.delete(input.workspaceId(), input.taskId(), input.userId());
        return null;
    }
}
