package com.ticks.auth.command;

import com.ticks.auth.dto.response.MfaVerifyResponse;

public record VerifyMfaCommand(String challengeToken, String code) implements Command<MfaVerifyResponse> { }
