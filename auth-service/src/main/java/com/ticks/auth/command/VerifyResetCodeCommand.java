package com.ticks.auth.command;

import com.ticks.auth.dto.request.VerifyResetCodeRequest;

public record VerifyResetCodeCommand(VerifyResetCodeRequest request) implements Command<Void> { }
