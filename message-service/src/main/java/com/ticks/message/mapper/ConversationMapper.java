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

    @Mapping(target = "participantIds", expression = "java(mapParticipantIds(entity))")
    @Mapping(target = "pinned", expression = "java(mapPinned(entity, userId))")
    ConversationResponseDto toResponse(ConversationEntity entity, UUID userId);

    default Set<UUID> mapParticipantIds(ConversationEntity entity) {
        return entity.getMembers().stream()
                .map(ConversationMemberEntity::getUserId)
                .collect(Collectors.toSet());
    }

    default boolean mapPinned(ConversationEntity entity, UUID userId) {
        return entity.getMembers().stream()
                .anyMatch(m -> userId.equals(m.getUserId()) && Boolean.TRUE.equals(m.getPinned()));
    }
}
