package bookbridge.service;

import bookbridge.exception.LibraryException;
import bookbridge.model.BookStatus;
import bookbridge.model.RequestOutcome;
import java.math.BigDecimal;
import java.util.Objects;

/** Compatibility workflow for the two recovered TSA2 request rules. */
public final class BorrowRequestGateway {
    public record Response(RequestOutcome outcome, String reference, BigDecimal estimatedFine, String message) { }
    private final LibraryService service;
    public BorrowRequestGateway(LibraryService service) { this.service = Objects.requireNonNull(service); }
    public Response request(String loanId, String isbn, String memberId, int requestedDays, int estimatedLateDays) throws LibraryException {
        BigDecimal quote = service.estimateLateFee(memberId, estimatedLateDays);
        var book = service.findBook(isbn).orElseThrow(() -> new bookbridge.exception.EntityNotFoundException("Unknown ISBN " + isbn));
        if (book.status() != BookStatus.AVAILABLE) {
            var result = Result.attempt(() -> service.reserveBook(isbn, memberId, requestedDays));
            return result.value().map(r -> new Response(RequestOutcome.RESERVED, r.reservationId(), quote, "Book is unavailable; reservation recorded."))
                .orElseGet(() -> new Response(RequestOutcome.REJECTED, "", quote, result.message()));
        }
        var result = Result.attempt(() -> service.issueLoan(loanId, isbn, memberId, requestedDays));
        return result.value().map(l -> new Response(RequestOutcome.ISSUED, l.loanId(), quote, "Loan issued."))
            .orElseGet(() -> new Response(RequestOutcome.REJECTED, "", quote, result.message()));
    }
}
