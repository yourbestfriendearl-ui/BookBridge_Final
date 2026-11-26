package bookbridge.model;

import java.math.BigDecimal;
import java.util.Objects;

public record MembershipPolicy(int maxActiveLoans, int maxLoanDays, BigDecimal dailyFine) {
    public MembershipPolicy {
        Objects.requireNonNull(dailyFine, "dailyFine");
        if (maxActiveLoans < 1 || maxLoanDays < 1 || dailyFine.signum() < 0)
            throw new IllegalArgumentException("Invalid membership policy.");
    }
}
