package com.ticks.message.mapper;

import org.mapstruct.Mapper;

import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.entity.DirectMessageEntity;


@Mapper(componentModel = "spring")
public interface DirectMessageMapper {

	DirectMessageResponseDto toResponse(DirectMessageEntity entity);
}
