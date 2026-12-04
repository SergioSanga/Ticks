package com.ticks.workspace.dto.response;

import com.ticks.workspace.enums.TaskPriority;
import com.ticks.workspace.enums.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Schema(description = "Task details")
public record TaskResponseDto(
        @Schema(description = "Task ID") UUID id,
        @Schema(description = "Task code") String code,
        @Schema(description = "Workspace ID") UUID workspaceId,
        @Schema(description = "Task title") String title,
        @Schema(description = "Task description") String description,
        @Schema(description = "Task status") TaskStatus status,
        @Schema(description = "Task priority") TaskPriority priority,
        @Schema(description = "Due date") LocalDate dueDate,
        @Schema(description = "Completion timestamp") LocalDateTime completedAt,
        @Schema(description = "ID of the creator user") UUID createdBy,
        @Schema(description = "Username of the creator") String createdByUsername,
        @Schema(description = "Display name of the creator") String createdByName,
        @Schema(description = "Channel ID from message-service") UUID channelId,
        @Schema(description = "Message ID from message-service") UUID messageId,
        @Schema(description = "Task assignees") List<TaskAssigneeDto> assignees,
        @Schema(description = "Creation timestamp") LocalDateTime createdAt,
        @Schema(description = "Last update timestamp") LocalDateTime updatedAt
) {}
