package com.library.loan;

import com.library.member.MemberType;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/**
 * Flat daily overdue fine policy for {@link MemberType#STANDARD} members (5,000 VND/day).
 */
@Component
public class StandardFineStrategy implements FineCalculationStrategy {

    private static final BigDecimal DAILY_RATE = new BigDecimal("5000");

    @Override
    public boolean supports(MemberType memberType) {
        return memberType == MemberType.STANDARD;
    }

    @Override
    public BigDecimal calculateFine(long overdueDays) {
        if (overdueDays <= 0) {
            return BigDecimal.ZERO;
        }
        return DAILY_RATE.multiply(BigDecimal.valueOf(overdueDays));
    }
}
