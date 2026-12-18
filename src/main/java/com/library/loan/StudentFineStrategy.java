package com.library.loan;

import com.library.member.MemberType;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/**
 * Discounted daily overdue fine policy for {@link MemberType#STUDENT} members (3,000 VND/day).
 */
@Component
public class StudentFineStrategy implements FineCalculationStrategy {

    private static final BigDecimal DAILY_RATE = new BigDecimal("3000");

    @Override
    public boolean supports(MemberType memberType) {
        return memberType == MemberType.STUDENT;
    }

    @Override
    public BigDecimal calculateFine(long overdueDays) {
        if (overdueDays <= 0) {
            return BigDecimal.ZERO;
        }
        return DAILY_RATE.multiply(BigDecimal.valueOf(overdueDays));
    }
}
