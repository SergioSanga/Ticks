package com.ticks.notification.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class CommandExecutor<I, O> {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    public O execute(I input) {
        preExecute(input);
        O output = onExecute(input);
        postExecute(output);
        return output;
    }

    protected void preExecute(I input) {
        log.debug("Pre-executing command {}", getClass().getSimpleName());
    }

    protected abstract O onExecute(I input);

    protected void postExecute(O output) {
        log.debug("Post-executing command {}", getClass().getSimpleName());
    }
}
