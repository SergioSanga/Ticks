package com.ticks.auth.dto;

public record MfaStatusResponse(boolean enabled, String method, String email) {}
