package com.ticks.message.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.MessageFileResponseDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.entity.MessageFileEntity;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Mapper(componentModel = "spring", imports = MessageTypeEnum.class)
public interface MessageMapper {

	@Mapping(source = "conversation.id", target = "conversationId")
	@Mapping(source = "conversation.workspaceId", target = "workspaceId")
	@Mapping(source = "conversation.type", target = "conversationType")
	@Mapping(source = "parent.id", target = "parentId")
	@Mapping(target = "replyCount", ignore = true)
	@Mapping(target = "reactions", ignore = true)
	@Mapping(target = "files", expression = "java(mapFiles(entity.getFiles()))")
	MessageResponseDto toResponse(MessageEntity entity);

	MessageFileResponseDto toFileResponse(MessageFileEntity entity);

	default List<MessageFileResponseDto> mapFiles(Set<MessageFileEntity> files) {
		return files.stream()
				.filter(file -> !file.isDeleted())
				.sorted(Comparator.comparing(MessageFileEntity::getOrderIndex))
				.map(this::toFileResponse)
				.toList();
	}

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "conversation", ignore = true)
	@Mapping(target = "userId", ignore = true)
	@Mapping(target = "parent", ignore = true)
	@Mapping(target = "replies", ignore = true)
	@Mapping(target = "files", ignore = true)
	@Mapping(target = "edited", ignore = true)
	@Mapping(target = "pinned", ignore = true)
	@Mapping(target = "contentDeleted", ignore = true)
	@Mapping(target = "deleted", ignore = true)
	@Mapping(target = "deletedAt", ignore = true)
	@Mapping(target = "content", expression = "java(request.content() != null ? request.content().trim() : \"\")")
	@Mapping(target = "messageType", expression = "java(request.messageType() != null ? request.messageType() : MessageTypeEnum.TEXT)")
	MessageEntity toEntity(CreateMessageRequestDto request);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "conversation", ignore = true)
	@Mapping(target = "userId", ignore = true)
	@Mapping(target = "parent", ignore = true)
	@Mapping(target = "replies", ignore = true)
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
		entity.setPinned(false);
	}
}
