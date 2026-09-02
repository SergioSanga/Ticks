package com.ticks.message.gateway.authservice;

import com.ticks.message.gateway.authservice.client.AuthServiceFeignClient;
import com.ticks.message.gateway.authservice.dto.response.UserResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class AuthServiceClientImpl implements AuthServiceClient {

    private final AuthServiceFeignClient feignClient;

    public AuthServiceClientImpl(AuthServiceFeignClient feignClient) {
        this.feignClient = feignClient;
    }

    @Override
    public List<UserResponse> getUsersByUsernames(List<String> usernames) {
        log.debug("Fetching {} users by usernames from auth-service", usernames.size());
        return feignClient.getUsersByUsernames(usernames);
    }
}
