package com.library.loan;

import com.library.member.MemberType;
import java.math.BigDecimal;

/**
 * Strategy interface for calculating overdue fines by membership tier (Strategy Pattern & OCP).
 */
public interface FineCalculationStrategy {

    boolean supports(MemberType memberType);

    /**
     * Calculates overdue fine for {@code overdueDays}. Implementations must return {@link BigDecimal#ZERO}
     * when {@code overdueDays <= 0}.
     */
    BigDecimal calculateFine(long overdueDays);
}
