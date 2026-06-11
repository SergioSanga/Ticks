package com.ticks.message.command;

public abstract class CommandExecutor<I, O> {

    public O execute(I input) {
        preExecute(input);
        O output = onExecute(input);
        postExecute(output);
        return output;
    }

    protected void preExecute(I input) {
    }

    protected abstract O onExecute(I input);

    protected void postExecute(O output) {
    }
}
