package com.ticks.auth.service;

import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.enums.UserStatus;

import java.util.List;
import java.util.UUID;

public interface UserService {

    UserResponse getUserById(UUID userId);

    List<UserResponse> getUsersBatch(List<UUID> userIds);

    List<UserResponse> getUsersByUsernames(List<String> usernames);

    UsernameAvailabilityResponse isUsernameAvailable(String username);

    UserResponse createUser(RegisterRequest request);

    UserResponse updateUsername(UUID userId, UpdateUsernameRequest request);

    UserResponse updateStatus(UUID userId, UserStatus status);

    void softDeleteUser(UUID id);

    void changePassword(UUID userId, ChangePasswordRequest request);

    void verifyEmail(String token);

    void resendVerification(String email);
}
