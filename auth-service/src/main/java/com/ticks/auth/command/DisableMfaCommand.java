package com.ticks.auth.command;

import java.util.UUID;

public record DisableMfaCommand(UUID userId) implements Command<Void> { }
