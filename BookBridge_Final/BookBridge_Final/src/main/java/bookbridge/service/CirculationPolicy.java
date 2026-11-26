package bookbridge.service;

import bookbridge.model.MembershipPolicy;
import bookbridge.model.MembershipType;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public final class CirculationPolicy {
    private final Map<MembershipType, MembershipPolicy> policies;
    public CirculationPolicy(Map<MembershipType, MembershipPolicy> policies) {
        EnumMap<MembershipType, MembershipPolicy> copy = new EnumMap<>(MembershipType.class);
        for (MembershipType type : MembershipType.values()) copy.put(type, Objects.requireNonNull(policies.get(type), "Missing " + type));
        this.policies = Collections.unmodifiableMap(copy);
    }
    public MembershipPolicy forType(MembershipType type) { return policies.get(Objects.requireNonNull(type)); }
    /** TSA2 durations/rates restored; active-loan caps retained from the supplied TSA3. */
    public static CirculationPolicy coursework() {
        return new CirculationPolicy(Map.of(
            MembershipType.STUDENT, new MembershipPolicy(2, 14, new BigDecimal("5.00")),
            MembershipType.FACULTY, new MembershipPolicy(4, 30, new BigDecimal("2.00")),
            MembershipType.GUEST, new MembershipPolicy(1, 7, new BigDecimal("10.00"))));
    }
}
