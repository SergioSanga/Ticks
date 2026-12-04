package com.ticks.file.command.file;

import com.ticks.file.command.CommandExecutor;
import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.service.FileItemService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetFileItemCommand extends CommandExecutor<UUID, FileItemResponse> {

    private final FileItemService fileItemService;

    public GetFileItemCommand(FileItemService fileItemService) {
        this.fileItemService = fileItemService;
    }

    @Override
    protected FileItemResponse onExecute(UUID id) {
        return fileItemService.getById(id);
    }
}
