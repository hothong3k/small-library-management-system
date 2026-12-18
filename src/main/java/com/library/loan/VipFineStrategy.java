package com.library.loan;

import com.library.member.MemberType;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/**
 * Grace-period overdue fine policy for {@link MemberType#VIP} members (3 grace days, then 5,000 VND/day).
 */
@Component
public class VipFineStrategy implements FineCalculationStrategy {

    private static final long GRACE_DAYS = 3L;
    private static final BigDecimal DAILY_RATE = new BigDecimal("5000");

    @Override
    public boolean supports(MemberType memberType) {
        return memberType == MemberType.VIP;
    }

    @Override
    public BigDecimal calculateFine(long overdueDays) {
        if (overdueDays <= GRACE_DAYS) {
            return BigDecimal.ZERO;
        }
        return DAILY_RATE.multiply(BigDecimal.valueOf(overdueDays - GRACE_DAYS));
    }
}
