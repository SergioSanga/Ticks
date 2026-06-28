package com.ticks.auth.dto.request;

import com.ticks.auth.enums.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
    @NotNull
    UserStatus status
) {}
