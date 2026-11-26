package bookbridge.service;

import bookbridge.model.*;
import java.util.*;

/** Deeply safe diagnostic value: all entity records are immutable. */
public record StateSnapshot(Map<String, LibraryBook> books, Map<String, Member> members,
                            Map<String, LoanRecord> activeLoans, List<Reservation> reservations,
                            Set<String> checkedOutIsbns, List<LoanRecord> history,
                            long nextReservationNumber) {
    public StateSnapshot {
        books = Collections.unmodifiableMap(new LinkedHashMap<>(books));
        members = Collections.unmodifiableMap(new LinkedHashMap<>(members));
        activeLoans = Collections.unmodifiableMap(new LinkedHashMap<>(activeLoans));
        reservations = List.copyOf(reservations);
        checkedOutIsbns = Collections.unmodifiableSet(new LinkedHashSet<>(checkedOutIsbns));
        history = List.copyOf(history);
    }
}
