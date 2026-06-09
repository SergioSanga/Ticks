package com.ticks.auth.command.input;

import java.util.UUID;

public record EnableMfaInput(UUID userId, String userEmail, String emailOverride) {
}
