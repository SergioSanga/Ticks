package com.ticks.auth.dto.request;

import com.ticks.auth.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
    @Schema(description = "New user status", example = "AWAY")
    @NotNull
    UserStatus status
) {}
