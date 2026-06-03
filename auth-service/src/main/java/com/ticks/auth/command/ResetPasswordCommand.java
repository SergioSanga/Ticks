package com.ticks.auth.command;

import com.ticks.auth.dto.request.ResetPasswordRequest;

public record ResetPasswordCommand(ResetPasswordRequest request) implements Command<Void> { }
