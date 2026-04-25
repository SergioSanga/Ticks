package com.ticks.modules.user.infrastructure.persistence.mapper;

import com.ticks.modules.user.domain.model.User;
import com.ticks.modules.user.infrastructure.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserPersistenceMapper {

    public UserEntity toEntity(User user) {
        return UserEntity.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .password(user.getPassword())
                .displayName(user.getDisplayName())
                .avatarUrl(user.getAvatarUrl())
                .status(user.getStatus())
                .lastSeenAt(user.getLastSeenAt())
                .build();
    }

    public User toDomain(UserEntity entity) {
        User user = new User();
        user.setId(entity.getId());
        user.setUsername(entity.getUsername());
        user.setEmail(entity.getEmail());
        user.setPassword(entity.getPassword());
        user.setDisplayName(entity.getDisplayName());
        user.setAvatarUrl(entity.getAvatarUrl());
        user.setStatus(entity.getStatus());
        user.setLastSeenAt(entity.getLastSeenAt());
        user.setCreatedAt(entity.getCreatedAt());
        user.setUpdatedAt(entity.getUpdatedAt());
        return user;
    }

}
