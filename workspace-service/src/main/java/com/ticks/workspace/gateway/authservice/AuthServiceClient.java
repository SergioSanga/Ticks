package com.ticks.workspace.gateway.authservice;

import com.ticks.workspace.gateway.authservice.dto.response.UserResponse;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AuthServiceClient {
    Map<UUID, UserResponse> getUsersBatch(List<UUID> userIds);
}
