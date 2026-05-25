package com.ticks.workspace.mapper;

import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.entity.Workspace;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WorkspaceMapper {

    WorkspaceResponseDto toResponse(Workspace workspace);
}