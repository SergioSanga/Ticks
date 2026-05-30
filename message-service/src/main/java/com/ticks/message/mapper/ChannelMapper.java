package com.ticks.message.mapper;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ChannelMapper {

    @Mapping(source = "type", target = "visibility")
    ChannelResponseDto toResponse(Channel channel);

    List<ChannelResponseDto> toResponse(List<Channel> channels);

    @Mapping(source = "visibility", target = "type")
    @Mapping(target = "workspaceId", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "members", ignore = true)
    @Mapping(target = "messages", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    Channel toEntity(ChannelCreateRequestDto request);

}
