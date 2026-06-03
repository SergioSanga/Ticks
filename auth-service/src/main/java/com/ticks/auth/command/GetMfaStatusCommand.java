package com.ticks.auth.command;

import com.ticks.auth.dto.response.MfaStatusResponse;

import java.util.UUID;

public record GetMfaStatusCommand(UUID userId) implements Command<MfaStatusResponse> { }
