package com.ticks.auth.command;

import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.dto.response.ResetChallengeResponse;

public record ForgotPasswordCommand(ForgotPasswordRequest request) implements Command<ResetChallengeResponse> { }
