package bookbridge.model;

import java.time.LocalDate;
import java.util.Objects;

public record Reservation(String reservationId, String isbn, String memberId,
                          LocalDate requestedOn, int requestedDays) {
    public Reservation {
        reservationId = LibraryBook.key(reservationId); isbn = LibraryBook.key(isbn); memberId = LibraryBook.key(memberId);
        Objects.requireNonNull(requestedOn, "requestedOn");
        if (requestedDays < 1) throw new IllegalArgumentException("Requested days must be positive.");
    }
}
