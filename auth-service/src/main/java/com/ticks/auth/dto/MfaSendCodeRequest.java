package com.ticks.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record MfaSendCodeRequest(@NotBlank String userId) {}
