package com.ticks.auth.command.input;

import com.ticks.auth.entity.User;

public record EnableMfaInput(User user, String email) {
}
