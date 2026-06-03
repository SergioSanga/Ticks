package com.ticks.auth.command;

import com.ticks.auth.dto.response.AuthResponse;

public record RefreshCommand(String refreshToken) implements Command<AuthResponse> { }
