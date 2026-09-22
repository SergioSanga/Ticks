package com.ticks.message.controller;

import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.service.MessageFileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.INTERNAL_MESSAGE_FILES)
public class InternalMessageFileController {

    private final MessageFileService messageFileService;

    public InternalMessageFileController(MessageFileService messageFileService) {
        this.messageFileService = messageFileService;
    }

    @DeleteMapping(ApiRoutes.INTERNAL_MESSAGE_FILE_BY_ITEM)
    public ResponseEntity<Void> removeByFileItem(@PathVariable UUID fileItemId) {
        messageFileService.removeByFileItem(fileItemId);
        return ResponseEntity.noContent().build();
    }
}
