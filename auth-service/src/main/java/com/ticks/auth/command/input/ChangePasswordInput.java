package com.ticks.auth.command.input;

import com.ticks.auth.dto.request.ChangePasswordRequest;

import java.util.UUID;

public record ChangePasswordInput(UUID userId, ChangePasswordRequest request) {
}
