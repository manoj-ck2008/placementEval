package com.agrelius.placementeval.generics;

import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Immutable sum type representing either a success value {@code T} or a typed failure {@code E}.
 */
public final class Result<T, E> {

    /**
     * Simple generic transformation interface without wildcard bounds.
     */
    public interface ValueMapper<A, B> {
        B apply(A input);
    }

    private final T value;
    private final E error;
    private final boolean ok;

    private Result(T value, E error, boolean ok) {
        this.value = value;
        this.error = error;
        this.ok = ok;
    }

    public static <T, E> Result<T, E> ok(T value) {
        return new Result<>(Objects.requireNonNull(value, "Result ok value must not be null"), null, true);
    }

    public static <T, E> Result<T, E> err(E error) {
        return new Result<>(null, Objects.requireNonNull(error, "Result error value must not be null"), false);
    }

    public boolean isOk() {
        return ok;
    }

    public boolean isErr() {
        return !ok;
    }

    public T value() {
        if (!ok) {
            throw new NoSuchElementException("Result holds an error: " + error);
        }
        return value;
    }

    public E error() {
        if (ok) {
            throw new NoSuchElementException("Result holds a success value: " + value);
        }
        return error;
    }

    public T orElse(T fallback) {
        return ok ? value : fallback;
    }

    public <U> Result<U, E> map(ValueMapper<T, U> mapper) {
        Objects.requireNonNull(mapper, "mapper must not be null");
        return ok ? ok(mapper.apply(value)) : err(error);
    }

    public <U> Result<U, E> flatMap(ValueMapper<T, Result<U, E>> mapper) {
        Objects.requireNonNull(mapper, "mapper must not be null");
        return ok ? Objects.requireNonNull(mapper.apply(value), "flatMap returned null") : err(error);
    }

    public <F> Result<T, F> mapError(ValueMapper<E, F> mapper) {
        Objects.requireNonNull(mapper, "mapper must not be null");
        return ok ? ok(value) : err(mapper.apply(error));
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Result<?, ?>)) {
            return false;
        }
        Result<?, ?> that = (Result<?, ?>) other;
        return ok == that.ok && Objects.equals(value, that.value) && Objects.equals(error, that.error);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ok, value, error);
    }

    @Override
    public String toString() {
        return ok ? "Result.Ok[" + value + "]" : "Result.Err[" + error + "]";
    }
}
