package com.library.loan;

import com.library.member.MemberType;
import java.math.BigDecimal;

/**
 * Progressive overdue fine policy (days 1-7: 5,000 VND/day; day 8+: 10,000 VND/day).
 * Demonstrates Open/Closed Principle as a drop-in alternative strategy for {@link MemberType#STANDARD}.
 */
public class ProgressiveFineStrategy implements FineCalculationStrategy {

    private static final long FIRST_TIER_DAYS = 7L;
    private static final BigDecimal FIRST_TIER_RATE = new BigDecimal("5000");
    private static final BigDecimal SECOND_TIER_RATE = new BigDecimal("10000");

    @Override
    public boolean supports(MemberType memberType) {
        return memberType == MemberType.STANDARD;
    }

    @Override
    public BigDecimal calculateFine(long overdueDays) {
        if (overdueDays <= 0) {
            return BigDecimal.ZERO;
        }
        if (overdueDays <= FIRST_TIER_DAYS) {
            return FIRST_TIER_RATE.multiply(BigDecimal.valueOf(overdueDays));
        }
        BigDecimal firstWeekFine = FIRST_TIER_RATE.multiply(BigDecimal.valueOf(FIRST_TIER_DAYS));
        BigDecimal extraFine = SECOND_TIER_RATE.multiply(BigDecimal.valueOf(overdueDays - FIRST_TIER_DAYS));
        return firstWeekFine.add(extraFine);
    }
}
