package bookbridge.exception;

public final class LoanLimitExceededException extends LibraryException {
    private static final long serialVersionUID = 1L;
    public LoanLimitExceededException(String message) { super(message); }
    public LoanLimitExceededException(String message, Throwable cause) { super(message, cause); }
}
