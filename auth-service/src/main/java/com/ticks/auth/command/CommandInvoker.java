package com.ticks.auth.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CommandInvoker {

    private static final Logger log = LoggerFactory.getLogger(CommandInvoker.class);

    public <T> T execute(Command<T> command, String description) {
        log.info("Executing command: {}", description);
        long start = System.currentTimeMillis();
        try {
            T result = command.execute();
            long elapsed = System.currentTimeMillis() - start;
            log.info("Command completed: {} ({}ms)", description, elapsed);
            return result;
        } catch (Exception e) {
            log.error("Command failed: {} - {}", description, e.getMessage());
            throw e;
        }
    }
}
