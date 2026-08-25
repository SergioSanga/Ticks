package com.ticks.auth.command;

import com.ticks.auth.exception.LocalizedException;
import com.ticks.auth.util.LogSanitizer;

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

    @Around("execution(* com.ticks.auth.command.CommandExecutor.execute(..))")
    public Object logCommand(ProceedingJoinPoint joinPoint) throws Throwable {
        String commandName = joinPoint.getTarget().getClass().getSimpleName();
        log.info("Executing {}", commandName);
        try {
            Object result = joinPoint.proceed();
            log.info("Completed {}", commandName);
            return result;
        } catch (LocalizedException e) {
            log.error("Failed {} — {}", commandName, LogSanitizer.sanitize(e.getMessage()));
            throw e;
        }
    }
}
