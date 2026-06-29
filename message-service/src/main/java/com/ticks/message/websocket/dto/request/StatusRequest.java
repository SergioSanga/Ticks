package com.ticks.message.websocket.dto.request;

import com.ticks.message.enums.UserStatus;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public record StatusRequest(String status) {

    private static final Set<String> VALID_STATUSES = Arrays.stream(UserStatus.values())
            .map(UserStatus::name)
            .collect(Collectors.toUnmodifiableSet());

    public boolean isValid() {
        return status != null && VALID_STATUSES.contains(status);
    }
}
