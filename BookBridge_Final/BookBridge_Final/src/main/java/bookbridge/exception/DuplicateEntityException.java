package bookbridge.exception;

public final class DuplicateEntityException extends LibraryException {
    private static final long serialVersionUID = 1L;
    public DuplicateEntityException(String message) { super(message); }
    public DuplicateEntityException(String message, Throwable cause) { super(message, cause); }
}
