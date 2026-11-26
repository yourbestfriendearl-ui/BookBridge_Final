package bookbridge.service;

import bookbridge.exception.LibraryException;
import java.util.Objects;
import java.util.Optional;

/** One generic recovery contract works for loans, reservations and other service values. */
public final class Result<T> {
    @FunctionalInterface public interface Operation<T> { T run() throws LibraryException; }
    private final T value;
    private final LibraryException failure;
    private Result(T value, LibraryException failure) { this.value = value; this.failure = failure; }
    public static <T> Result<T> attempt(Operation<T> operation) {
        Objects.requireNonNull(operation, "operation");
        try { return new Result<>(Objects.requireNonNull(operation.run(), "result"), null); }
        catch (LibraryException failure) { return new Result<>(null, failure); }
    }
    public boolean succeeded() { return failure == null; }
    public Optional<T> value() { return Optional.ofNullable(value); }
    public Optional<LibraryException> failure() { return Optional.ofNullable(failure); }
    public String message() { return succeeded() ? "Completed." : failure.getMessage(); }
}
