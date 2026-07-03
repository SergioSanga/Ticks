package com.ticks.message.mapper;

import java.util.UUID;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.entity.DirectMessageEntity;
import com.ticks.message.entity.DmMessageEntity;

@Mapper(componentModel = "spring", imports = MessageTypeEnum.class)
public interface DmMessageMapper {

	@Mapping(source = "directMessage.id", target = "dmId")
	@Mapping(source = "directMessage.workspaceId", target = "workspaceId")
	@Mapping(target = "recipientId", expression = "java(resolveRecipient(entity))")
	DmMessageResponseDto toResponse(DmMessageEntity entity);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "directMessage", ignore = true)
	@Mapping(target = "senderId", ignore = true)
	@Mapping(target = "content", expression = "java(request.content().trim())")
	@Mapping(target = "messageType", expression = "java(request.messageType() != null ? request.messageType() : MessageTypeEnum.TEXT)")
	@Mapping(target = "edited", ignore = true)
	@Mapping(target = "deleted", ignore = true)
	@Mapping(target = "deletedAt", ignore = true)
	DmMessageEntity toEntity(CreateDmMessageRequestDto request);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "directMessage", ignore = true)
	@Mapping(target = "senderId", ignore = true)
	@Mapping(target = "messageType", ignore = true)
	@Mapping(target = "edited", ignore = true)
	@Mapping(target = "deleted", ignore = true)
	@Mapping(target = "deletedAt", ignore = true)
	@Mapping(target = "content", expression = "java(request.content().trim())")
	void updateEntityFromRequest(UpdateMessageRequestDto request, @MappingTarget DmMessageEntity entity);

	default UUID resolveRecipient(DmMessageEntity entity) {
		DirectMessageEntity dm = entity.getDirectMessage();
		return dm.getUser1Id().equals(entity.getSenderId())
			? dm.getUser2Id()
			: dm.getUser1Id();
	}
}
