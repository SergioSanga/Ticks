package com.ticks.message.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.entity.MessageEntity;

@Mapper(componentModel = "spring", imports = MessageTypeEnum.class)
public interface MessageMapper {

	@Mapping(source = "channel.id", target = "channelId")
	@Mapping(source = "channel.workspaceId", target = "workspaceId")
	@Mapping(source = "parent.id", target = "parentId")
	@Mapping(target = "replyCount", ignore = true)
	MessageResponseDto toResponse(MessageEntity entity);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "channel", ignore = true)
	@Mapping(target = "userId", ignore = true)
	@Mapping(target = "parent", ignore = true)
	@Mapping(target = "replies", ignore = true)
	@Mapping(target = "reactions", ignore = true)
	@Mapping(target = "files", ignore = true)
	@Mapping(target = "edited", ignore = true)
	@Mapping(target = "pinned", ignore = true)
	@Mapping(target = "contentDeleted", ignore = true)
	@Mapping(target = "deleted", ignore = true)
	@Mapping(target = "deletedAt", ignore = true)
	@Mapping(target = "content", expression = "java(request.content().trim())")
	@Mapping(target = "messageType", expression = "java(request.messageType() != null ? request.messageType() : MessageTypeEnum.TEXT)")
	MessageEntity toEntity(CreateMessageRequestDto request);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "channel", ignore = true)
	@Mapping(target = "userId", ignore = true)
	@Mapping(target = "parent", ignore = true)
	@Mapping(target = "replies", ignore = true)
	@Mapping(target = "reactions", ignore = true)
	@Mapping(target = "files", ignore = true)
	@Mapping(target = "edited", ignore = true)
	@Mapping(target = "pinned", ignore = true)
	@Mapping(target = "contentDeleted", ignore = true)
	@Mapping(target = "deleted", ignore = true)
	@Mapping(target = "deletedAt", ignore = true)
	@Mapping(target = "messageType", ignore = true)
	@Mapping(target = "content", expression = "java(request.content().trim())")
	void updateEntityFromRequest(UpdateMessageRequestDto request, @MappingTarget MessageEntity entity);

	default void applyTombstone(MessageEntity entity) {
		entity.setContent("");
		entity.setContentDeleted(true);
	}
}
