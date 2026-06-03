package com.ticks.auth.command;

import com.ticks.auth.dto.request.ChangePasswordRequest;

import java.util.UUID;

public record ChangePasswordCommand(UUID userId, ChangePasswordRequest request) implements Command<Void> { }
