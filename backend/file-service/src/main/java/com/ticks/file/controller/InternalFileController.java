package com.ticks.file.controller;

import com.ticks.file.constant.ApiRoutes;
import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.service.FileItemService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.API_INTERNAL + ApiRoutes.FILES)
public class InternalFileController {

    private final FileItemService fileItemService;

    public InternalFileController(FileItemService fileItemService) {
        this.fileItemService = fileItemService;
    }

    @PostMapping(ApiRoutes.FILES_BATCH)
    public ResponseEntity<List<FileItemResponse>> getFilesBatch(@RequestBody List<UUID> fileIds) {
        return ResponseEntity.ok(fileItemService.getByIds(fileIds));
    }
}
