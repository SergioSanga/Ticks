package com.ticks.workspace.gateway.authservice.client;

import com.ticks.workspace.gateway.authservice.dto.response.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "auth-service")
public interface AuthServiceFeignClient {

    @PostMapping("/api/internal/users/batch")
    List<UserResponse> getUsersBatch(@RequestBody List<UUID> userIds);
}
