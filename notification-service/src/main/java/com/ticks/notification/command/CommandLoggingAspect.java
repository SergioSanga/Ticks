package com.ticks.notification.command;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class CommandLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(CommandLoggingAspect.class);

    @Around("execution(* com.ticks.notification.command.CommandExecutor.execute(..))")
    public Object logCommand(ProceedingJoinPoint joinPoint) throws Throwable {
        String commandName = joinPoint.getTarget().getClass().getSimpleName();
        log.debug("Executing command: {}", commandName);

        try {
            Object result = joinPoint.proceed();
            log.debug("Command {} completed successfully", commandName);
            return result;
        } catch (Exception e) {
            log.error("Command {} failed: {}", commandName, e.getMessage());
            throw e;
        }
    }
}
