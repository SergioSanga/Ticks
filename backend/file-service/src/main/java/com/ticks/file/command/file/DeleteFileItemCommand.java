package com.ticks.file.command.file;

import com.ticks.file.command.CommandExecutor;
import com.ticks.file.command.input.DeleteFileItemInput;
import com.ticks.file.service.FileItemService;
import org.springframework.stereotype.Service;

@Service
public class DeleteFileItemCommand extends CommandExecutor<DeleteFileItemInput, Void> {

    private final FileItemService fileItemService;

    public DeleteFileItemCommand(FileItemService fileItemService) {
        this.fileItemService = fileItemService;
    }

    @Override
    protected Void onExecute(DeleteFileItemInput input) {
        fileItemService.softDelete(input.id(), input.userId());
        return null;
    }
}
