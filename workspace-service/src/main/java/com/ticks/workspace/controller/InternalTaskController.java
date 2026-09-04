package com.ticks.workspace.controller;

import com.ticks.workspace.constants.ApiRoutes;
import com.ticks.workspace.service.TaskService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.API_INTERNAL)
public class InternalTaskController {

    private final TaskService taskService;

    public InternalTaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/tasks/clear-by-message/{messageId}")
    public ResponseEntity<Void> clearByMessage(@PathVariable UUID messageId) {
        taskService.clearMessageLink(messageId);
        return ResponseEntity.ok().build();
    }
}
