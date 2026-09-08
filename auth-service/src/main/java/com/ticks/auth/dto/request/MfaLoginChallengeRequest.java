package com.ticks.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.ToString;

public record MfaLoginChallengeRequest(@NotBlank @ToString.Exclude String challengeToken) {}
