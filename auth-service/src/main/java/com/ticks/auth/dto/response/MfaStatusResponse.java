package com.ticks.auth.dto.response;

public record MfaStatusResponse(boolean enabled, String method, String email) {}
