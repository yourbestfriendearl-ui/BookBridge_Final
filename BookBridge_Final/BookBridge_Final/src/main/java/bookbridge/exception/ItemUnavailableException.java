package bookbridge.exception;

public final class ItemUnavailableException extends LibraryException {
    private static final long serialVersionUID = 1L;
    public ItemUnavailableException(String message) { super(message); }
    public ItemUnavailableException(String message, Throwable cause) { super(message, cause); }
}
