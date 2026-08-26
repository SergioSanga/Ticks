package com.ticks.auth.service;

import com.ticks.auth.dto.request.GoogleAuthRequest;
import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    AuthResponse loginWithGoogle(GoogleAuthRequest request);

    AuthResponse refresh(String refreshTokenValue);

    void logout(String refreshTokenValue);
}
