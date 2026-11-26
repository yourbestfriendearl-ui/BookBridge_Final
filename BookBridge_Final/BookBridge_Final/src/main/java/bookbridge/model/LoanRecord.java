package bookbridge.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public record LoanRecord(String loanId, String isbn, String memberId,
                         LocalDate issuedOn, LocalDate dueOn,
                         LocalDate returnedOn, BigDecimal dailyFineRate) {
    public LoanRecord {
        loanId = LibraryBook.key(loanId); isbn = LibraryBook.key(isbn); memberId = LibraryBook.key(memberId);
        Objects.requireNonNull(issuedOn, "issuedOn"); Objects.requireNonNull(dueOn, "dueOn");
        Objects.requireNonNull(dailyFineRate, "dailyFineRate");
        if (dueOn.isBefore(issuedOn) || dailyFineRate.signum() < 0 || (returnedOn != null && returnedOn.isBefore(issuedOn)))
            throw new IllegalArgumentException("Invalid loan dates or fine rate.");
    }
    public LoanStatus status(LocalDate asOf) {
        Objects.requireNonNull(asOf, "asOf");
        if (returnedOn != null) return LoanStatus.RETURNED;
        return dueOn.isBefore(asOf) ? LoanStatus.OVERDUE : LoanStatus.ACTIVE;
    }
    public boolean isOverdue(LocalDate asOf) { return status(asOf) == LoanStatus.OVERDUE; }
    public BigDecimal estimatedFine(LocalDate asOf) {
        Objects.requireNonNull(asOf, "asOf");
        LocalDate end = returnedOn == null ? asOf : returnedOn;
        long days = Math.max(0, ChronoUnit.DAYS.between(dueOn, end));
        return dailyFineRate.multiply(BigDecimal.valueOf(days)).setScale(2, RoundingMode.HALF_UP);
    }
    public LoanRecord returned(LocalDate on) {
        return new LoanRecord(loanId, isbn, memberId, issuedOn, dueOn, on, dailyFineRate);
    }
}
