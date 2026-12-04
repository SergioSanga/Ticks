package com.ticks.notification.mapper;

import com.ticks.notification.entity.NotificationEntity;
import com.ticks.notification.dto.response.NotificationResponseDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    NotificationResponseDto toResponse(NotificationEntity notification);
}
