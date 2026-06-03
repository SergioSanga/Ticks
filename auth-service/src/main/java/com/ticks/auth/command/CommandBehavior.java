package com.ticks.auth.command;

public interface CommandBehavior {
    <R> R handle(Command<R> command, CommandHandlerDelegate<R> next);
}
