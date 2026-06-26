package com.ticks.message.mapper;

import java.util.UUID;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.entity.DirectMessageEntity;
import com.ticks.message.entity.DmMessageEntity;

@Mapper(componentModel = "spring")
public interface DmMessageMapper {

	@Mapping(source = "directMessage.id", target = "dmId")
	@Mapping(source = "directMessage.workspaceId", target = "workspaceId")
	@Mapping(target = "recipientId", expression = "java(resolveRecipient(entity))")
	DmMessageResponseDto toResponse(DmMessageEntity entity);

	default UUID resolveRecipient(DmMessageEntity entity) {
		DirectMessageEntity dm = entity.getDirectMessage();
		return dm.getUser1Id().equals(entity.getSenderId())
			? dm.getUser2Id()
			: dm.getUser1Id();
	}
}
