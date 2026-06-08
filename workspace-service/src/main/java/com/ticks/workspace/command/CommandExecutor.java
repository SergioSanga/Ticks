package com.ticks.workspace.command;

public abstract class CommandExecutor<I, O> {

    protected CommandExecutor() {
    }

    public O execute(I input) {
        preExecute(input);
        O output = onExecute(input);
        postExecute(output);
        return output;
    }

    protected abstract void preExecute(I input);

    protected abstract O onExecute(I input);

    protected abstract void postExecute(O output);
}
