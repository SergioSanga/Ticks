package com.ticks.auth.command;

import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.entity.User;

public record EnableMfaCommand(User user, String email) implements Command<MfaStatusResponse> { }
