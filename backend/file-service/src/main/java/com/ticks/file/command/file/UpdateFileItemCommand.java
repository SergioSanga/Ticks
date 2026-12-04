package com.ticks.file.command.file;

import com.ticks.file.command.CommandExecutor;
import com.ticks.file.command.input.UpdateFileItemInput;
import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.service.FileItemService;
import org.springframework.stereotype.Service;

@Service
public class UpdateFileItemCommand extends CommandExecutor<UpdateFileItemInput, FileItemResponse> {

    private final FileItemService fileItemService;

    public UpdateFileItemCommand(FileItemService fileItemService) {
        this.fileItemService = fileItemService;
    }

    @Override
    protected FileItemResponse onExecute(UpdateFileItemInput input) {
        return fileItemService.update(input.id(), input.userId(), input.request());
    }
}
