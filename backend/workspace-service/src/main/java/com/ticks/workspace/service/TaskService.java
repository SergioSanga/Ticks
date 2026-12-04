package com.ticks.workspace.service;

import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.request.UpdateTaskRequestDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import java.util.List;
import java.util.UUID;

public interface TaskService {

    TaskResponseDto create(CreateTaskRequestDto dto, UUID workspaceId, UUID userId);

    List<TaskResponseDto> findAll(UUID workspaceId, UUID userId);

    List<TaskResponseDto> findAll(UUID workspaceId, UUID userId, com.ticks.workspace.enums.TaskScope scope);

    List<TaskResponseDto> findAll(UUID workspaceId, UUID userId, com.ticks.workspace.enums.TaskScope scope, UUID channelId);

    TaskResponseDto findById(UUID workspaceId, UUID taskId, UUID userId);

    TaskResponseDto update(UpdateTaskRequestDto dto, UUID workspaceId, UUID taskId, UUID userId);

    void delete(UUID workspaceId, UUID taskId, UUID userId);

    void clearMessageLink(UUID messageId);
}
