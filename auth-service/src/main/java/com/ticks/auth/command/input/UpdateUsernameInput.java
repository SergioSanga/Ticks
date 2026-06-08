package com.ticks.auth.command.input;

import com.ticks.auth.dto.request.UpdateUsernameRequest;

import java.util.UUID;

public record UpdateUsernameInput(UUID userId, UpdateUsernameRequest request) {
}
