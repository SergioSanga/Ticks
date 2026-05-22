package com.ticks.auth.dto.response;

public record MfaVerifyResponse(boolean valid, String userId, String error) {}
