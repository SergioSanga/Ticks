package com.ticks.auth.dto.transfer;

import java.util.UUID;

public record AuthenticatedUser(UUID id, String email) {}
