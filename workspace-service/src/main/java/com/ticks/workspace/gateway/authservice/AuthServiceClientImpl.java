package com.ticks.workspace.gateway.authservice;

import com.ticks.workspace.gateway.authservice.client.AuthServiceFeignClient;
import com.ticks.workspace.gateway.authservice.dto.response.UserResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AuthServiceClientImpl implements AuthServiceClient {

    private final AuthServiceFeignClient feignClient;

    public AuthServiceClientImpl(AuthServiceFeignClient feignClient) {
        this.feignClient = feignClient;
    }

    @Override
    public Map<UUID, UserResponse> getUsersBatch(List<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            log.debug("Fetching {} users from auth-service", userIds.size());
            List<UserResponse> users = feignClient.getUsersBatch(userIds);
            return users.stream()
                    .collect(Collectors.toMap(UserResponse::id, Function.identity()));
        } catch (Exception e) {
            log.warn("Failed to fetch users from auth-service", e);
            return Collections.emptyMap();
        }
    }
}
