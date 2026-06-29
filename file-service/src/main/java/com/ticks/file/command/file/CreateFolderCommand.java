package com.ticks.file.command.file;

import com.ticks.file.command.CommandExecutor;
import com.ticks.file.command.input.CreateFolderInput;
import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.service.FileItemService;
import org.springframework.stereotype.Service;

@Service
public class CreateFolderCommand extends CommandExecutor<CreateFolderInput, FileItemResponse> {

    private final FileItemService fileItemService;

    public CreateFolderCommand(FileItemService fileItemService) {
        this.fileItemService = fileItemService;
    }

    @Override
    protected FileItemResponse onExecute(CreateFolderInput input) {
        return fileItemService.createFolder(input.workspaceId(), input.userId(), input.request());
    }
}
