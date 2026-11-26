package bookbridge.service;

import bookbridge.model.MembershipType;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public record CirculationSummary(long availableBooks, long checkedOutBooks, long reservedBooks,
                                 int activeLoans, int pendingReservations,
                                 Map<MembershipType, Long> activeLoansByType,
                                 BigDecimal totalEstimatedFines) {
    public CirculationSummary {
        EnumMap<MembershipType, Long> copy = new EnumMap<>(MembershipType.class);
        copy.putAll(activeLoansByType);
        activeLoansByType = Collections.unmodifiableMap(copy);
    }
}
