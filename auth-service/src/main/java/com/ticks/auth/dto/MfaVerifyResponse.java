package com.ticks.auth.dto;

public record MfaVerifyResponse(boolean valid, String userId, String error) {}
