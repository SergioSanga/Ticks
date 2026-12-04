package com.ticks.message.mapper;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ChannelMapper {

    @Mapping(target = "favorite", ignore = true)
    ChannelResponseDto toResponse(ConversationEntity conversation);

    List<ChannelResponseDto> toResponse(List<ConversationEntity> conversations);

    @Mapping(target = "workspaceId", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "type", ignore = true)
    @Mapping(target = "directKey", ignore = true)
    @Mapping(target = "members", ignore = true)
    @Mapping(target = "messages", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    ConversationEntity toEntity(ChannelCreateRequestDto request);

    @Mapping(target = "memberUserIds", expression = "java(mapMemberUserIds(conversation.getMembers()))")
    @Mapping(target = "favorite", ignore = true)
    ChannelDto toDto(ConversationEntity conversation);

    ChannelResponseDto toResponseFromDto(ChannelDto dto);

    List<ChannelResponseDto> toResponseFromDto(List<ChannelDto> dtos);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "type", ignore = true)
    @Mapping(target = "directKey", ignore = true)
    @Mapping(target = "members", ignore = true)
    @Mapping(target = "messages", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    ConversationEntity toEntity(ChannelDto dto);

    default Set<UUID> mapMemberUserIds(Set<ConversationMemberEntity> members) {
        if (members == null) return Set.of();
        return members.stream()
                .map(ConversationMemberEntity::getUserId)
                .collect(Collectors.toSet());
    }

    ChannelMemberResponseDto toMemberResponse(ConversationMemberEntity member);

    default List<ChannelDto> toDto(List<ConversationEntity> conversations) {
        if (conversations == null) return List.of();
        return conversations.stream().map(this::toDto).toList();
    }
}
