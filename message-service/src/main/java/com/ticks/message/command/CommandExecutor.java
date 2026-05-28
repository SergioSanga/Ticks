package com.ticks.message.command;

public abstract class CommandExecutor {

    public void execute() {
        this.preExecute();
        this.onExecute();
        this.postExecute();
    }

    protected abstract void preExecute();

    protected abstract void onExecute();

    protected abstract void postExecute();
}
