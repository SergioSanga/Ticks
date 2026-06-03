package com.ticks.auth.command.behavior;

import com.ticks.auth.command.Command;
import com.ticks.auth.command.CommandBehavior;
import com.ticks.auth.command.CommandHandlerDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class LoggingBehavior implements CommandBehavior {

    private static final Logger log = LoggerFactory.getLogger(LoggingBehavior.class);

    @Override
    public <R> R handle(Command<R> command, CommandHandlerDelegate<R> next) {
        String name = command.getClass().getSimpleName();
        log.info("Executing: {}", name);
        long start = System.currentTimeMillis();
        try {
            R result = next.handle();
            log.info("Completed: {} ({}ms)", name, System.currentTimeMillis() - start);
            return result;
        } catch (Exception e) {
            log.error("Failed: {} - {}", name, e.getMessage());
            throw e;
        }
    }
}
