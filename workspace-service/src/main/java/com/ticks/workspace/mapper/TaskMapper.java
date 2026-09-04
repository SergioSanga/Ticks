package com.ticks.workspace.mapper;

import com.ticks.workspace.dto.response.TaskAssigneeDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.entity.TaskAssigneeEntity;
import com.ticks.workspace.entity.TaskEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TaskMapper {

    @Mapping(target = "workspaceId", source = "workspace.id")
    @Mapping(target = "code", source = "code")
    TaskResponseDto toResponse(TaskEntity task);

    TaskAssigneeDto toAssigneeDto(TaskAssigneeEntity assignee);
}
