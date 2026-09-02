package com.ticks.message.gateway.authservice;

import com.ticks.message.gateway.authservice.dto.response.UserResponse;

import java.util.List;

public interface AuthServiceClient {

    List<UserResponse> getUsersByUsernames(List<String> usernames);
}
