package com.ticks.message.mapper;

import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ConversationMapper {

    @Mapping(target = "participantIds", expression = "java(mapParticipantIds(entity))")
    ConversationResponseDto toResponse(ConversationEntity entity);

    default Set<UUID> mapParticipantIds(ConversationEntity entity) {
        return entity.getMembers().stream()
                .map(ConversationMemberEntity::getUserId)
                .collect(Collectors.toSet());
    }
}
