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
import com.ticks.file.dto.response.DownloadUrlResponse;
import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.service.FileItemService;
import com.ticks.file.service.StoredObject;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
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
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.BASE)
@Tag(name = "Files", description = "File and folder management endpoints")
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
    @Operation(summary = "Upload a file", description = "Uploads a file to a workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "File uploaded successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid file or parameters")
    })
    public ResponseEntity<FileItemResponse> upload(
            @Parameter(description = "Workspace ID") @RequestParam UUID workspaceId,
            @Parameter(description = "Parent folder ID (optional)") @RequestParam(required = false) UUID parentId,
            @Parameter(description = "File to upload") @RequestParam MultipartFile file,
            @Parameter(hidden = true) @AuthenticationPrincipal UUID userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(uploadFileCommand.execute(new UploadFileInput(workspaceId, userId, file, parentId)));
    }

    @PostMapping(ApiRoutes.FOLDERS)
    @Operation(summary = "Create a folder", description = "Creates a new folder in a workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Folder created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input")
    })
    public ResponseEntity<FileItemResponse> createFolder(
            @Parameter(description = "Workspace ID") @RequestParam UUID workspaceId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Folder creation data")
            @Valid @RequestBody CreateFolderRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal UUID userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(createFolderCommand.execute(new CreateFolderInput(workspaceId, userId, request)));
    }

    @GetMapping(ApiRoutes.BY_ID)
    @Operation(summary = "Get file/folder by ID", description = "Returns a file or folder by its ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "File/folder retrieved"),
        @ApiResponse(responseCode = "404", description = "File/folder not found")
    })
    public ResponseEntity<FileItemResponse> getById(
            @Parameter(description = "File/folder ID") @PathVariable UUID id) {
        return ResponseEntity.ok(getFileItemCommand.execute(id));
    }

    @GetMapping(ApiRoutes.DOWNLOAD_URL)
    @Operation(summary = "Get a download URL", description = "Returns a short-lived URL that forces the file to download")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Download URL generated"),
        @ApiResponse(responseCode = "404", description = "File not found or not downloadable")
    })
    public ResponseEntity<DownloadUrlResponse> getDownloadUrl(
            @Parameter(description = "File ID") @PathVariable UUID id) {
        return ResponseEntity.ok(new DownloadUrlResponse(fileItemService.getDownloadUrl(id)));
    }

    @GetMapping(ApiRoutes.CONTENT)
    @Operation(summary = "Stream file content", description = "Streams a file's content inline for same-origin rendering")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "File content streamed"),
        @ApiResponse(responseCode = "404", description = "File not found or not viewable")
    })
    public ResponseEntity<StreamingResponseBody> getContent(
            @Parameter(description = "File ID") @PathVariable UUID id) {
        return stream(fileItemService.loadContent(id), "inline");
    }

    @GetMapping(ApiRoutes.DOWNLOAD)
    @Operation(summary = "Download a file", description = "Streams a file with an attachment disposition so the browser downloads it")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "File streamed for download"),
        @ApiResponse(responseCode = "404", description = "File not found or not downloadable")
    })
    public ResponseEntity<StreamingResponseBody> download(
            @Parameter(description = "File ID") @PathVariable UUID id) {
        return stream(fileItemService.loadContent(id), "attachment");
    }

    private ResponseEntity<StreamingResponseBody> stream(StoredObject object, String dispositionType) {
        return ResponseEntity.ok()
                .contentType(mediaType(object.contentType()))
                .contentLength(object.contentLength())
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(dispositionType, object.fileName()))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(outputStream -> {
                    InputStream inputStream = object.inputStream();
                    try (inputStream) {
                        inputStream.transferTo(outputStream);
                    }
                });
    }

    private MediaType mediaType(String contentType) {
        try {
            return contentType == null ? MediaType.APPLICATION_OCTET_STREAM
                    : MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private String contentDisposition(String type, String fileName) {
        String name = fileName == null ? "file" : fileName;
        String fallback = name.replaceAll("[^A-Za-z0-9._-]", "_");
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
        return type + "; filename=\"" + fallback + "\"; filename*=UTF-8''" + encoded;
    }

    @GetMapping(ApiRoutes.BY_WORKSPACE)
    @Operation(summary = "List files by workspace", description = "Returns all files and folders in a workspace")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Files retrieved successfully"))
    public ResponseEntity<List<FileItemResponse>> listByWorkspace(
            @Parameter(description = "Workspace ID") @PathVariable UUID workspaceId) {
        return ResponseEntity.ok(fileItemService.listByWorkspace(workspaceId));
    }

    @GetMapping(ApiRoutes.BY_PARENT)
    @Operation(summary = "List files by parent folder", description = "Returns files and folders inside a parent folder")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Files retrieved successfully"))
    public ResponseEntity<List<FileItemResponse>> listByParent(
            @Parameter(description = "Parent folder ID") @PathVariable UUID parentId) {
        return ResponseEntity.ok(fileItemService.listByParent(parentId));
    }

    @PutMapping(ApiRoutes.BY_ID)
    @Operation(summary = "Update file/folder", description = "Updates a file or folder metadata")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "File/folder updated"),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "File/folder not found")
    })
    public ResponseEntity<FileItemResponse> update(
            @Parameter(description = "File/folder ID") @PathVariable UUID id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Update data")
            @Valid @RequestBody UpdateFileItemRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok(updateFileItemCommand.execute(new UpdateFileItemInput(id, userId, request)));
    }

    @DeleteMapping(ApiRoutes.BY_ID)
    @Operation(summary = "Soft delete file/folder", description = "Soft deletes a file or folder by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "File/folder deleted"),
        @ApiResponse(responseCode = "404", description = "File/folder not found")
    })
    public ResponseEntity<Void> softDelete(
            @Parameter(description = "File/folder ID") @PathVariable UUID id,
            @Parameter(hidden = true) @AuthenticationPrincipal UUID userId) {
        deleteFileItemCommand.execute(new DeleteFileItemInput(id, userId));
        return ResponseEntity.noContent().build();
    }
}
