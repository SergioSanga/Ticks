package com.ticks.file.command.file;

import com.ticks.file.command.CommandExecutor;
import com.ticks.file.command.input.UploadFileInput;
import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.service.FileItemService;
import org.springframework.stereotype.Service;

@Service
public class UploadFileCommand extends CommandExecutor<UploadFileInput, FileItemResponse> {

    private final FileItemService fileItemService;

    public UploadFileCommand(FileItemService fileItemService) {
        this.fileItemService = fileItemService;
    }

    @Override
    protected FileItemResponse onExecute(UploadFileInput input) {
        return fileItemService.upload(input.workspaceId(), input.userId(), input.file(), input.parentId());
    }
}
