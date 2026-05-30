package com.ticks.workspace.command;

public abstract class AbstractCommand extends CommandExecutor {

    @Override
    protected void preExecute() {}

    @Override
    protected void postExecute() {}
}