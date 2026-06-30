package com.ticks.auth.dto.transfer;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(hidden = true)
public record AuthenticatedUser(UUID id, String email) {}
