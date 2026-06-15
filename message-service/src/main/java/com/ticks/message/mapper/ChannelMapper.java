package com.ticks.message.mapper;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.model.entity.ChannelEntity;
import com.ticks.message.model.entity.ChannelMemberEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ChannelMapper {

    @Mapping(source = "type", target = "visibility")
    @Mapping(target = "favorite", ignore = true)
    ChannelResponseDto toResponse(ChannelEntity channel);

    List<ChannelResponseDto> toResponse(List<ChannelEntity> channels);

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
    ChannelEntity toEntity(ChannelCreateRequestDto request);

    @Mapping(source = "type", target = "type")
    @Mapping(target = "memberUserIds", expression = "java(mapMemberUserIds(channel.getMembers()))")
    @Mapping(target = "favorite", ignore = true)
    ChannelDto toDto(ChannelEntity channel);

    @Mapping(source = "type", target = "visibility")
    ChannelResponseDto toResponseFromDto(ChannelDto dto);

    List<ChannelResponseDto> toResponseFromDto(List<ChannelDto> dtos);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "members", ignore = true)
    @Mapping(target = "messages", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    ChannelEntity toEntity(ChannelDto dto);

    default Set<UUID> mapMemberUserIds(Set<ChannelMemberEntity> members) {
        if (members == null) return Set.of();
        return members.stream()
                .map(ChannelMemberEntity::getUserId)
                .collect(Collectors.toSet());
    }

    ChannelMemberResponseDto toMemberResponse(ChannelMemberEntity member);

    default List<ChannelDto> toDto(List<ChannelEntity> channels) {
        if (channels == null) return List.of();
        return channels.stream().map(this::toDto).toList();
    }
}
