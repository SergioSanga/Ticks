package com.ticks.auth.command;

public record LogoutCommand(String refreshToken) implements Command<Void> { }
