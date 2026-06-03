package com.ticks.auth.command;

import com.ticks.auth.dto.response.MfaSendCodeResponse;

import java.util.UUID;

public record SendMfaCodeCommand(UUID userId) implements Command<MfaSendCodeResponse> { }
