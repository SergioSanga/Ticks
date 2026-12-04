package com.ticks.workspace.mapper;

import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.entity.WorkspaceEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface WorkspaceMapper {

    @Mapping(target = "memberCount", source = "count")
    WorkspaceResponseDto toResponse(WorkspaceEntity workspace, int count);
}