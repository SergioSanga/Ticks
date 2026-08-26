package com.ticks.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record GoogleAuthRequest(
    @NotBlank(message = "error.oauth2.token_required")
    String token
) {}
