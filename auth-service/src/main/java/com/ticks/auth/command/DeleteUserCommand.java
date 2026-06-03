package com.ticks.auth.command;

import java.util.UUID;

public record DeleteUserCommand(UUID userId) implements Command<Void> { }
