package bookbridge.exception;

public final class EntityNotFoundException extends LibraryException {
    private static final long serialVersionUID = 1L;
    public EntityNotFoundException(String message) { super(message); }
    public EntityNotFoundException(String message, Throwable cause) { super(message, cause); }
}
