package com.ticks.message.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.entity.MessageEntity;

@Mapper(componentModel = "spring")
public interface MessageMapper {
	@Mapping(source = "channel.id", target = "channelId")
	@Mapping(source = "channel.workspaceId", target = "workspaceId")
	@Mapping(source = "parent.id", target = "parentId")
	MessageResponseDto toResponse(MessageEntity entity);
}
