package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

public record MfaEnableRequest(
    @Schema(description = "Email to receive MFA codes", example = "user@ticks.com")
    String email
) {}
