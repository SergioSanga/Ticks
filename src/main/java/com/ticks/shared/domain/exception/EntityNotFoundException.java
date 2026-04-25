package com.ticks.shared.domain.exception;

public class EntityNotFoundException extends DomainException {

    public EntityNotFoundException(String entityName, String id) {
        super(String.format("%s with id '%s' not found", entityName, id));
    }

    public EntityNotFoundException(String message) {
        super(message);
    }

}
