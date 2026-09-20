package com.ticks.workspace.controller;

import com.ticks.workspace.command.input.CreateTaskInput;
import com.ticks.workspace.command.input.DeleteTaskInput;
import com.ticks.workspace.command.input.FindAllTasksInput;
import com.ticks.workspace.command.input.FindTaskByIdInput;
import com.ticks.workspace.command.input.UpdateTaskInput;
import com.ticks.workspace.command.task.CreateTaskCommand;
import com.ticks.workspace.command.task.DeleteTaskCommand;
import com.ticks.workspace.command.task.FindAllTasksCommand;
import com.ticks.workspace.command.task.FindTaskByIdCommand;
import com.ticks.workspace.command.task.UpdateTaskCommand;
import com.ticks.workspace.constants.ApiRoutes;
import com.ticks.workspace.constants.SecurityConstants;
import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.request.UpdateTaskRequestDto;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.WORKSPACES)
@Tag(name = "Tasks", description = "Task management endpoints")
public class TaskController {

    private final CreateTaskCommand createTaskCommand;
    private final FindAllTasksCommand findAllTasksCommand;
    private final FindTaskByIdCommand findTaskByIdCommand;
    private final UpdateTaskCommand updateTaskCommand;
    private final DeleteTaskCommand deleteTaskCommand;

    public TaskController(CreateTaskCommand createTaskCommand,
                          FindAllTasksCommand findAllTasksCommand,
                          FindTaskByIdCommand findTaskByIdCommand,
                          UpdateTaskCommand updateTaskCommand,
                          DeleteTaskCommand deleteTaskCommand) {
        this.createTaskCommand = createTaskCommand;
        this.findAllTasksCommand = findAllTasksCommand;
        this.findTaskByIdCommand = findTaskByIdCommand;
        this.updateTaskCommand = updateTaskCommand;
        this.deleteTaskCommand = deleteTaskCommand;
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

    @GetMapping(ApiRoutes.TASKS)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List tasks", description = "Returns tasks for the specified workspace. Use scope=PARTICIPATING for creator/assignee only")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tasks retrieved successfully"),
        @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<List<TaskResponseDto>> findAll(
            @org.springframework.web.bind.annotation.RequestParam(required = false) UUID channelId,
            @Parameter(description = "Workspace ID") @PathVariable UUID workspaceId,
            @Parameter(description = "Filter scope", example = "PARTICIPATING") @org.springframework.web.bind.annotation.RequestParam(required = false) String scope,
            @Parameter(description = "Authenticated user ID")
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        com.ticks.workspace.enums.TaskScope taskScope = parseScope(scope);
        return ResponseEntity.ok(findAllTasksCommand.execute(new FindAllTasksInput(workspaceId, userId, taskScope, channelId)));
    }

    private com.ticks.workspace.enums.TaskScope parseScope(String scope) {
        if (scope == null || scope.isBlank()) {
            return com.ticks.workspace.enums.TaskScope.ALL;
        }
        try {
            return com.ticks.workspace.enums.TaskScope.valueOf(scope.toUpperCase());
        } catch (IllegalArgumentException e) {
            return com.ticks.workspace.enums.TaskScope.ALL;
        }
    }

    @GetMapping(ApiRoutes.TASK_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get task by ID", description = "Returns a task by its ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Task retrieved successfully"),
        @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Task not found")
    })
    public ResponseEntity<TaskResponseDto> findById(
            @Parameter(description = "Workspace ID") @PathVariable UUID workspaceId,
            @Parameter(description = "Task ID") @PathVariable UUID taskId,
            @Parameter(description = "Authenticated user ID")
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(findTaskByIdCommand.execute(new FindTaskByIdInput(workspaceId, taskId, userId)));
    }

    @PatchMapping(ApiRoutes.TASK_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update task", description = "Updates an existing task")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Task updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Task not found")
    })
    public ResponseEntity<TaskResponseDto> update(
            @Parameter(description = "Workspace ID") @PathVariable UUID workspaceId,
            @Parameter(description = "Task ID") @PathVariable UUID taskId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Task update data")
            @Valid @RequestBody UpdateTaskRequestDto dto,
            @Parameter(description = "Authenticated user ID")
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return ResponseEntity.ok(updateTaskCommand.execute(new UpdateTaskInput(workspaceId, taskId, userId, dto)));
    }

    @DeleteMapping(ApiRoutes.TASK_BY_ID)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Delete task", description = "Deletes a task by its ID")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Task deleted successfully"),
        @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Task not found")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Workspace ID") @PathVariable UUID workspaceId,
            @Parameter(description = "Task ID") @PathVariable UUID taskId,
            @Parameter(description = "Authenticated user ID")
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        deleteTaskCommand.execute(new DeleteTaskInput(workspaceId, taskId, userId));
        return ResponseEntity.noContent().build();
    }
}
