package com.ticks.auth.command;

@FunctionalInterface
public interface CommandHandlerDelegate<R> {
    R handle();
}
