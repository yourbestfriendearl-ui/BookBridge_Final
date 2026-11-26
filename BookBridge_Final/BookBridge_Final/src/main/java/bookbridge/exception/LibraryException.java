package bookbridge.exception;

/** Expected, recoverable circulation failure. UI callers must handle or propagate it. */
public class LibraryException extends Exception {
    private static final long serialVersionUID = 1L;
    public LibraryException(String message) { super(message); }
    public LibraryException(String message, Throwable cause) { super(message, cause); }
}
