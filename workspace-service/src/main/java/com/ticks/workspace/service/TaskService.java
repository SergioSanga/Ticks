package com.ticks.workspace.service;

import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import java.util.UUID;

public interface TaskService {

    TaskResponseDto create(CreateTaskRequestDto dto, UUID workspaceId, UUID userId);
}
