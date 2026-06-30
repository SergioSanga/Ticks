package com.ticks.workspace.controller;

import com.ticks.workspace.command.input.CreateTaskInput;
import com.ticks.workspace.command.task.CreateTaskCommand;
import com.ticks.workspace.constants.ApiRoutes;
import com.ticks.workspace.constants.SecurityConstants;
import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.WORKSPACES)
@Tag(name = "Tasks", description = "Task management endpoints")
public class TaskController {

    private final CreateTaskCommand createTaskCommand;

    public TaskController(CreateTaskCommand createTaskCommand) {
        this.createTaskCommand = createTaskCommand;
    }

    @PostMapping(ApiRoutes.TASKS)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a task", description = "Creates a new task in the specified workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Task created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<TaskResponseDto> create(
            @Parameter(description = "Workspace ID") @PathVariable UUID workspaceId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Task creation data")
            @Valid @RequestBody CreateTaskRequestDto dto,
            @Parameter(description = "Authenticated user ID")
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        TaskResponseDto response = createTaskCommand.execute(new CreateTaskInput(workspaceId, userId, dto));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
