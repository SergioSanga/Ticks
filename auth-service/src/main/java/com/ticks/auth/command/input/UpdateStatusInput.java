package com.ticks.auth.command.input;

import com.ticks.auth.dto.request.UpdateStatusRequest;

import java.util.UUID;

public record UpdateStatusInput(UUID userId, UpdateStatusRequest request) {
}
