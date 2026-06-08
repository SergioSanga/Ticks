package com.ticks.workspace.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractCommand<I, O> extends CommandExecutor<I, O> {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    protected void preExecute(I input) {
        log.debug("Pre-executing command {}", getClass().getSimpleName());
    }

    @Override
    protected void postExecute(O output) {
        log.debug("Post-executing command {}", getClass().getSimpleName());
    }
}
