package bookbridge.exception;

public final class InvalidLoanRequestException extends LibraryException {
    private static final long serialVersionUID = 1L;
    public InvalidLoanRequestException(String message) { super(message); }
    public InvalidLoanRequestException(String message, Throwable cause) { super(message, cause); }
}
