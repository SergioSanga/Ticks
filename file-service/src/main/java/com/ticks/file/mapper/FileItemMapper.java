package com.ticks.file.mapper;

import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.entity.FileItemEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface FileItemMapper {

    @Mapping(target = "parentId", source = "parent.id")
    FileItemResponse toResponse(FileItemEntity entity);

    List<FileItemResponse> toResponseList(List<FileItemEntity> entities);
}
