package com.ticks.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record MfaSendCodeRequest(@NotBlank String userId) {}
