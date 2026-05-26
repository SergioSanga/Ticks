package com.ticks.auth.command;

@FunctionalInterface
public interface Command<T> {
    T execute();
}
