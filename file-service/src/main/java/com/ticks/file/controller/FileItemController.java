package com.ticks.file.controller;

import com.ticks.file.command.file.CreateFolderCommand;
import com.ticks.file.command.file.DeleteFileItemCommand;
import com.ticks.file.command.file.GetFileItemCommand;
import com.ticks.file.command.file.UpdateFileItemCommand;
import com.ticks.file.command.file.UploadFileCommand;
import com.ticks.file.command.input.CreateFolderInput;
import com.ticks.file.command.input.DeleteFileItemInput;
import com.ticks.file.command.input.UpdateFileItemInput;
import com.ticks.file.command.input.UploadFileInput;
import com.ticks.file.constant.ApiRoutes;
import com.ticks.file.dto.request.CreateFolderRequest;
import com.ticks.file.dto.request.UpdateFileItemRequest;
import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.service.FileItemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.BASE)
public class FileItemController {

    private final UploadFileCommand uploadFileCommand;
    private final CreateFolderCommand createFolderCommand;
    private final GetFileItemCommand getFileItemCommand;
    private final UpdateFileItemCommand updateFileItemCommand;
    private final DeleteFileItemCommand deleteFileItemCommand;
    private final FileItemService fileItemService;

    public FileItemController(UploadFileCommand uploadFileCommand,
                              CreateFolderCommand createFolderCommand,
                              GetFileItemCommand getFileItemCommand,
                              UpdateFileItemCommand updateFileItemCommand,
                              DeleteFileItemCommand deleteFileItemCommand,
                              FileItemService fileItemService) {
        this.uploadFileCommand = uploadFileCommand;
        this.createFolderCommand = createFolderCommand;
        this.getFileItemCommand = getFileItemCommand;
        this.updateFileItemCommand = updateFileItemCommand;
        this.deleteFileItemCommand = deleteFileItemCommand;
        this.fileItemService = fileItemService;
    }

    @PostMapping(ApiRoutes.UPLOAD)
    public ResponseEntity<FileItemResponse> upload(
            @RequestParam UUID workspaceId,
            @RequestParam(required = false) UUID parentId,
            @RequestParam MultipartFile file,
            @AuthenticationPrincipal UUID userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(uploadFileCommand.execute(new UploadFileInput(workspaceId, userId, file, parentId)));
    }

    @PostMapping(ApiRoutes.FOLDERS)
    public ResponseEntity<FileItemResponse> createFolder(
            @RequestParam UUID workspaceId,
            @Valid @RequestBody CreateFolderRequest request,
            @AuthenticationPrincipal UUID userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(createFolderCommand.execute(new CreateFolderInput(workspaceId, userId, request)));
    }

    @GetMapping(ApiRoutes.BY_ID)
    public ResponseEntity<FileItemResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(getFileItemCommand.execute(id));
    }

    @GetMapping(ApiRoutes.BY_WORKSPACE)
    public ResponseEntity<List<FileItemResponse>> listByWorkspace(@PathVariable UUID workspaceId) {
        return ResponseEntity.ok(fileItemService.listByWorkspace(workspaceId));
    }

    @GetMapping(ApiRoutes.BY_PARENT)
    public ResponseEntity<List<FileItemResponse>> listByParent(@PathVariable UUID parentId) {
        return ResponseEntity.ok(fileItemService.listByParent(parentId));
    }

    @PutMapping(ApiRoutes.BY_ID)
    public ResponseEntity<FileItemResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateFileItemRequest request,
            @AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok(updateFileItemCommand.execute(new UpdateFileItemInput(id, userId, request)));
    }

    @DeleteMapping(ApiRoutes.BY_ID)
    public ResponseEntity<Void> softDelete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UUID userId) {
        deleteFileItemCommand.execute(new DeleteFileItemInput(id, userId));
        return ResponseEntity.noContent().build();
    }
}
