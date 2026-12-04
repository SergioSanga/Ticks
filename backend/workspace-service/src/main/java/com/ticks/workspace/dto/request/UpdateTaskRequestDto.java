package com.ticks.workspace.dto.request;

import com.ticks.workspace.enums.TaskPriority;
import com.ticks.workspace.enums.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Schema(description = "Task update request")
public record UpdateTaskRequestDto(
        @Schema(description = "Task code", example = "SYN-128")
        @Size(min = 3, max = 20, message = "{validation.task.code.size}")
        String code,

        @Schema(description = "Task title", example = "Implement login")
        @Size(min = 1, max = 255, message = "{validation.task.title.size}")
        String title,

        @Schema(description = "Task description", example = "Add authentication")
        String description,

        @Schema(description = "Task status", example = "IN_PROGRESS")
        TaskStatus status,

        @Schema(description = "Task priority", example = "HIGH")
        TaskPriority priority,

        @Schema(description = "Due date", example = "2026-07-15")
        LocalDate dueDate,

        @Schema(description = "Channel ID from message-service", nullable = true)
        UUID channelId,

        @Schema(description = "Message ID from message-service", nullable = true)
        UUID messageId,

        @Schema(description = "User IDs to assign to this task")
        Set<UUID> assigneeIds
) {}
