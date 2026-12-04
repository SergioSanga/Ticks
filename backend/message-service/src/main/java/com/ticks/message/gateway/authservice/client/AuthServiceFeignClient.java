package com.ticks.message.gateway.authservice.client;

import com.ticks.message.gateway.authservice.dto.response.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "auth-service")
public interface AuthServiceFeignClient {

    @PostMapping("/api/internal/users/by-usernames")
    List<UserResponse> getUsersByUsernames(@RequestBody List<String> usernames);
}
