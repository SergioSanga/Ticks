package com.ticks.auth.command;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CommandBus {

    private final Map<Class<?>, CommandHandler<?, ?>> handlers;
    private final List<CommandBehavior> behaviors;

    public CommandBus(List<CommandHandler<?, ?>> handlerList, List<CommandBehavior> behaviors) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(CommandHandler::commandType, h -> h));
        this.behaviors = behaviors;
    }

    @SuppressWarnings("unchecked")
    public <R> R send(Command<R> command) {
        CommandHandler<Command<R>, R> handler =
                (CommandHandler<Command<R>, R>) handlers.get(command.getClass());

        if (handler == null) {
            throw new IllegalStateException("No handler registered for: " + command.getClass().getSimpleName());
        }

        // Safe cast: commandType() guarantees C == command.getClass()
        return buildPipeline(command, handler, 0).handle();
    }

    private <R> CommandHandlerDelegate<R> buildPipeline(
            Command<R> command,
            CommandHandler<Command<R>, R> handler,
            int index) {

        if (index >= behaviors.size()) {
            return () -> handler.handle(command);
        }

        CommandBehavior behavior = behaviors.get(index);
        CommandHandlerDelegate<R> next = buildPipeline(command, handler, index + 1);
        return () -> behavior.handle(command, next);
    }
}
