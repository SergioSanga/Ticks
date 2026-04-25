package com.ticks.shared.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public abstract class BaseId<T> {

    private final T value;

    protected BaseId(T value) {
        this.value = Objects.requireNonNull(value, "Id value cannot be null");
    }

    public T getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BaseId<?> baseId = (BaseId<?>) o;
        return Objects.equals(value, baseId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }

    public static UUID generateUUID() {
        return UUID.randomUUID();
    }

}
